package um.tesoreria.facturador.hexagonal.facturacion.procesos.envio.application.usecases;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import um.tesoreria.facturador.configuration.FacturacionEnvioProperties;
import um.tesoreria.facturador.hexagonal.facturacion.procesos.envio.application.service.LimitadorTasa;
import um.tesoreria.facturador.hexagonal.facturacion.procesos.envio.domain.model.EnvioReclamado;
import um.tesoreria.facturador.hexagonal.facturacion.procesos.envio.domain.model.EstadoEnvioFacturacion;
import um.tesoreria.facturador.hexagonal.facturacion.procesos.envio.domain.model.ResultadoDespacho;
import um.tesoreria.facturador.hexagonal.facturacion.procesos.envio.domain.model.ResultadoEnvioRemoto;
import um.tesoreria.facturador.hexagonal.facturacion.procesos.envio.domain.model.TipoResultadoEnvio;
import um.tesoreria.facturador.hexagonal.facturacion.procesos.envio.domain.ports.in.DespacharEnviosUseCase;
import um.tesoreria.facturador.hexagonal.facturacion.procesos.envio.domain.ports.out.EnvioFacturacionRepository;
import um.tesoreria.facturador.hexagonal.facturacion.procesos.envio.domain.ports.out.ReciboEnvioGateway;

import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;

@Component
@RequiredArgsConstructor
@Slf4j
public class DespacharEnviosUseCaseImpl implements DespacharEnviosUseCase {

    private final EnvioFacturacionRepository repository;
    private final ReciboEnvioGateway reciboEnvioGateway;
    private final FacturacionEnvioProperties properties;
    private final LimitadorTasa limitadorTasa;

    @Override
    public ResultadoDespacho despachar() {
        if (!properties.isEnabled()) {
            return ResultadoDespacho.vacio();
        }
        List<EnvioReclamado> lote;
        try {
            lote = repository.reclamar(properties.getLote(), properties.getLeaseSegundos());
        } catch (RuntimeException e) {
            log.error("Envío de facturas: no se pudo reclamar el lote: {}", e.getMessage());
            return ResultadoDespacho.vacio();
        }
        if (lote == null || lote.isEmpty()) {
            return ResultadoDespacho.vacio();
        }
        int hilos = Math.min(Math.max(1, properties.getConcurrencia()), lote.size());
        ExecutorService executor = Executors.newFixedThreadPool(hilos, runnable -> {
            Thread thread = new Thread(runnable, "envio-facturacion-electronica");
            thread.setDaemon(true);
            return thread;
        });
        List<Future<CuentaEnvio>> resultados = new ArrayList<>();
        try {
            for (EnvioReclamado item : lote) {
                resultados.add(executor.submit(() -> procesar(item)));
            }
            int enviados = 0;
            int transitorios = 0;
            int definitivos = 0;
            for (Future<CuentaEnvio> resultado : resultados) {
                try {
                    CuentaEnvio cuenta = resultado.get();
                    if (cuenta == CuentaEnvio.ENVIADO) {
                        enviados++;
                    } else if (cuenta == CuentaEnvio.ERROR_TRANSITORIO) {
                        transitorios++;
                    } else if (cuenta == CuentaEnvio.ERROR_DEFINITIVO) {
                        definitivos++;
                    }
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                    break;
                } catch (ExecutionException e) {
                    log.error("Envío de facturas: fallo inesperado en una tarea: {}", e.getCause() == null
                            ? e.getMessage() : e.getCause().getMessage());
                }
            }
            log.info("Envío de facturas: lote de {} reclamado(s), {} enviado(s), {} con error transitorio, {} con error definitivo",
                    lote.size(), enviados, transitorios, definitivos);
            return ResultadoDespacho.builder()
                    .reclamados(lote.size())
                    .enviados(enviados)
                    .erroresTransitorios(transitorios)
                    .erroresDefinitivos(definitivos)
                    .build();
        } finally {
            executor.shutdown();
            try {
                if (!executor.awaitTermination(30, TimeUnit.SECONDS)) {
                    executor.shutdownNow();
                }
            } catch (InterruptedException e) {
                executor.shutdownNow();
                Thread.currentThread().interrupt();
            }
        }
    }

    private CuentaEnvio procesar(EnvioReclamado envio) {
        limitadorTasa.esperarTurno();
        ResultadoEnvioRemoto resultado;
        try {
            resultado = reciboEnvioGateway.enviar(envio.getFacturacionElectronicaId());
        } catch (RuntimeException e) {
            log.warn("Envío de facturas: error llamando al sender para {}: {}",
                    envio.getFacturacionElectronicaId(), e.getMessage());
            resultado = ResultadoEnvioRemoto.transitorio("SENDER_NO_DISPONIBLE", e.getMessage());
        }
        if (resultado == null || resultado.getTipo() == null) {
            resultado = ResultadoEnvioRemoto.transitorio("RESULTADO_INVALIDO", "El sender no informó un resultado");
        }
        EstadoEnvioFacturacion estado;
        String codigo = resultado.getCodigo();
        String mensaje = resultado.getMensaje();
        OffsetDateTime proximoIntento = null;
        CuentaEnvio cuenta;
        switch (resultado.getTipo()) {
            case ENVIADO -> {
                estado = EstadoEnvioFacturacion.ENVIADA;
                codigo = null;
                mensaje = null;
                cuenta = CuentaEnvio.ENVIADO;
            }
            case ERROR_PERMANENTE -> {
                estado = EstadoEnvioFacturacion.ERROR_DEFINITIVO;
                cuenta = CuentaEnvio.ERROR_DEFINITIVO;
            }
            case ERROR_TRANSITORIO -> {
                if (envio.getIntentos() >= properties.getMaxIntentos()) {
                    estado = EstadoEnvioFacturacion.ERROR_DEFINITIVO;
                    mensaje = "Se agotaron los intentos de envío (último error: "
                            + (codigo == null ? "DESCONOCIDO" : codigo) + " - "
                            + (mensaje == null ? "" : mensaje) + ")";
                    codigo = "REINTENTOS_AGOTADOS";
                    cuenta = CuentaEnvio.ERROR_DEFINITIVO;
                } else {
                    estado = EstadoEnvioFacturacion.ERROR_TRANSITORIO;
                    long minutos = properties.backoffMinutosPara(envio.getIntentos());
                    proximoIntento = OffsetDateTime.now(ZoneOffset.UTC).plusMinutes(minutos);
                    cuenta = CuentaEnvio.ERROR_TRANSITORIO;
                }
            }
            default -> {
                estado = EstadoEnvioFacturacion.ERROR_TRANSITORIO;
                codigo = "RESULTADO_INVALIDO";
                mensaje = "Resultado del sender desconocido";
                proximoIntento = OffsetDateTime.now(ZoneOffset.UTC)
                        .plusMinutes(properties.backoffMinutosPara(envio.getIntentos()));
                cuenta = CuentaEnvio.ERROR_TRANSITORIO;
            }
        }
        try {
            repository.registrarResultado(envio.getFacturacionElectronicaId(), envio.getLeaseToken(),
                    estado, codigo, mensaje, proximoIntento);
        } catch (RuntimeException e) {
            log.warn("Envío de facturas: no se pudo registrar el resultado de {} (lease perdido o core no disponible): {}",
                    envio.getFacturacionElectronicaId(), e.getMessage());
        }
        return cuenta;
    }

    private enum CuentaEnvio {
        ENVIADO,
        ERROR_TRANSITORIO,
        ERROR_DEFINITIVO
    }
}
