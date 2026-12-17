package um.tesoreria.facturador.hexagonal.facturacion.procesos.envio.infrastructure.client.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.OffsetDateTime;

@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class RegistrarResultadoEnvioRequestDto {

    private String leaseToken;
    private String estado;
    private String errorCodigo;
    private String errorMensaje;
    private OffsetDateTime proximoIntento;
}
