package um.tesoreria.facturador.hexagonal.facturacion.procesos.emision.application.usecases;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import um.tesoreria.facturador.configuration.FacturacionProperties;
import um.tesoreria.facturador.hexagonal.facturacion.datos.chequeraPago.application.service.ChequeraPagoService;
import um.tesoreria.facturador.hexagonal.facturacion.datos.comprobante.application.service.ComprobanteService;
import um.tesoreria.facturador.hexagonal.facturacion.datos.chequeraFacturacionElectronica.domain.model.ChequeraFacturacionElectronica;
import um.tesoreria.facturador.hexagonal.facturacion.datos.facturacionElectronica.application.service.FacturacionElectronicaService;
import um.tesoreria.facturador.hexagonal.facturacion.datos.facturacionElectronica.domain.model.FacturacionElectronica;
import um.tesoreria.facturador.hexagonal.facturacion.procesos.emision.domain.ports.in.FacturarCuotaUseCase;
import um.tesoreria.facturador.hexagonal.facturacion.procesos.emision.domain.ports.in.FacturarPendientesUseCase;

import java.time.LocalTime;
import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicBoolean;

@Component
@RequiredArgsConstructor
@Slf4j
public class FacturarPendientesUseCaseImpl implements FacturarPendientesUseCase {

    private static final Integer COMPROBANTE_FACTURA = 14;

    private final ChequeraPagoService chequeraPagoService;
    private final FacturarCuotaUseCase facturarCuotaUseCase;
    private final ComprobanteService comprobanteService;
    private final FacturacionElectronicaService facturacionElectronicaService;
    private final FacturacionProperties facturacionProperties;

    /** Evita que el cron y el disparo manual (o dos disparos manuales) emitan en paralelo. */
    private final AtomicBoolean ejecutando = new AtomicBoolean(false);

    @Override
    public String facturarPendientes() {
        if (!ejecutando.compareAndSet(false, true)) {
            log.warn("Emisión de facturas ya en curso; se omite esta ejecución");
            return "Proceso en curso";
        }
        try {
            OffsetDateTime ahora = OffsetDateTime.now().with(LocalTime.MIDNIGHT);
            OffsetDateTime desde = ahora.minusDays(facturacionProperties.getDiasAtras());
            OffsetDateTime hasta = ahora.plusDays(facturacionProperties.getDiasAdelante());
            var pagos = chequeraPagoService.getPendientes(desde, hasta);
            if (pagos.isEmpty()) {
                log.info("Emisión de facturas: sin pagos pendientes entre {} y {}", desde, hasta);
                return "Fin proceso";
            }

            var comprobante = comprobanteService.getById(COMPROBANTE_FACTURA);
            if (comprobante.getFacturacionElectronica() == 0) {
                log.info("Emisión de facturas: el comprobante {} no factura electrónicamente", COMPROBANTE_FACTURA);
                return "Fin proceso";
            }

            Map<Long, Optional<ChequeraFacturacionElectronica>> chequeras = new HashMap<>();
            var lote = new ArrayList<FacturacionElectronica>();
            int emitidas = 0;
            int registradas = 0;
            int noFacturadas = 0;

            for (var pago : pagos) {
                try {
                    var factura = facturarCuotaUseCase.emitir(pago, comprobante, chequeras);
                    if (factura == null) {
                        noFacturadas++;
                        continue;
                    }
                    lote.add(factura);
                    emitidas++;
                    if (lote.size() >= facturacionProperties.getLoteSize()) {
                        registradas += registrarLote(lote);
                    }
                } catch (Exception e) {
                    noFacturadas++;
                    log.error("No se pudo facturar el pago {}: {}", pago.getChequeraPagoId(), e.getMessage());
                }
            }
            if (!lote.isEmpty()) {
                registradas += registrarLote(lote);
            }

            log.info("Emisión de facturas finalizada entre {} y {}: {} emitidas, {} registradas, {} no facturadas",
                    desde, hasta, emitidas, registradas, noFacturadas);
            return "Fin proceso";
        } finally {
            ejecutando.set(false);
        }
    }

    /**
     * Registra el lote en una sola transacción de core (y un solo SUMMARY de auditoría).
     * Si el lote falla entero, se reintenta factura por factura para no perder ningún CAE
     * ya emitido por AFIP; lo que tampoco se pueda registrar queda en el log con su CAE.
     */
    private int registrarLote(List<FacturacionElectronica> lote) {
        List<FacturacionElectronica> pendientes = List.copyOf(lote);
        lote.clear();
        try {
            return facturacionElectronicaService.registrarLote(pendientes).size();
        } catch (Exception e) {
            log.error("Falló el registro del lote de {} facturas; se reintenta una por una: {}",
                    pendientes.size(), e.getMessage());
            int registradas = 0;
            for (FacturacionElectronica factura : pendientes) {
                try {
                    facturacionElectronicaService.registrar(factura);
                    registradas++;
                } catch (Exception ex) {
                    log.error("CAE {} del pago {} no se pudo registrar: {}",
                            factura.getCae(), factura.getChequeraPagoId(), ex.getMessage());
                }
            }
            return registradas;
        }
    }

}
