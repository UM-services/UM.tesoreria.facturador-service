package um.tesoreria.facturador.hexagonal.facturacion.procesos.envio.infrastructure.client.adapter;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import um.tesoreria.facturador.hexagonal.facturacion.procesos.envio.domain.model.ResultadoEnvioRemoto;
import um.tesoreria.facturador.hexagonal.facturacion.procesos.envio.domain.ports.out.ReciboEnvioGateway;
import um.tesoreria.facturador.hexagonal.facturacion.procesos.envio.infrastructure.client.ReciboEnvioClient;
import um.tesoreria.facturador.hexagonal.facturacion.procesos.envio.infrastructure.client.dto.ResultadoEnvioReciboDto;

@Component
@RequiredArgsConstructor
public class ReciboEnvioClientAdapter implements ReciboEnvioGateway {

    private final ReciboEnvioClient client;

    @Override
    public ResultadoEnvioRemoto enviar(Long facturacionElectronicaId) {
        ResultadoEnvioReciboDto response = client.enviar(facturacionElectronicaId);
        if (response == null || response.getEstado() == null) {
            return ResultadoEnvioRemoto.transitorio("RESULTADO_INVALIDO", "El sender no informó un resultado");
        }
        return switch (response.getEstado().trim().toUpperCase()) {
            case "ENVIADO" -> ResultadoEnvioRemoto.enviado();
            case "ERROR_PERMANENTE" -> ResultadoEnvioRemoto.permanente(
                    response.getCodigo(), response.getMensaje());
            case "ERROR_TRANSITORIO" -> ResultadoEnvioRemoto.transitorio(
                    response.getCodigo(), response.getMensaje());
            default -> ResultadoEnvioRemoto.transitorio("RESULTADO_INVALIDO",
                    "Estado devuelto por sender desconocido: " + response.getEstado());
        };
    }
}
