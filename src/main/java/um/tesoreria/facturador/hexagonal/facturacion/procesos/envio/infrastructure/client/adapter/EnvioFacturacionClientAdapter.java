package um.tesoreria.facturador.hexagonal.facturacion.procesos.envio.infrastructure.client.adapter;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import um.tesoreria.facturador.hexagonal.facturacion.procesos.envio.domain.model.EnvioReclamado;
import um.tesoreria.facturador.hexagonal.facturacion.procesos.envio.domain.model.EstadoEnvioFacturacion;
import um.tesoreria.facturador.hexagonal.facturacion.procesos.envio.domain.ports.out.EnvioFacturacionRepository;
import um.tesoreria.facturador.hexagonal.facturacion.procesos.envio.infrastructure.client.EnvioFacturacionCoreClient;
import um.tesoreria.facturador.hexagonal.facturacion.procesos.envio.infrastructure.client.dto.ReclamarEnviosRequestDto;
import um.tesoreria.facturador.hexagonal.facturacion.procesos.envio.infrastructure.client.dto.RegistrarResultadoEnvioRequestDto;

import java.time.OffsetDateTime;
import java.util.List;

@Component
@RequiredArgsConstructor
public class EnvioFacturacionClientAdapter implements EnvioFacturacionRepository {

    private final EnvioFacturacionCoreClient client;

    @Override
    public List<EnvioReclamado> reclamar(int lote, long leaseSegundos) {
        var response = client.reclamar(ReclamarEnviosRequestDto.builder()
                .lote(lote)
                .leaseSegundos(leaseSegundos)
                .build());
        if (response == null) {
            return List.of();
        }
        return response.stream()
                .filter(item -> item.getFacturacionElectronicaId() != null)
                .map(item -> EnvioReclamado.builder()
                        .facturacionElectronicaId(item.getFacturacionElectronicaId())
                        .intentos(item.getIntentos())
                        .leaseToken(item.getLeaseToken())
                        .leaseHasta(item.getLeaseHasta())
                        .prioridad(item.getPrioridad())
                        .build())
                .toList();
    }

    @Override
    public void registrarResultado(Long facturacionElectronicaId, String leaseToken,
                                   EstadoEnvioFacturacion estado, String errorCodigo,
                                   String errorMensaje, OffsetDateTime proximoIntento) {
        client.registrarResultado(facturacionElectronicaId, RegistrarResultadoEnvioRequestDto.builder()
                .leaseToken(leaseToken)
                .estado(estado == null ? null : estado.name())
                .errorCodigo(errorCodigo)
                .errorMensaje(errorMensaje)
                .proximoIntento(proximoIntento)
                .build());
    }
}
