package um.tesoreria.facturador.hexagonal.facturacion.procesos.envio.infrastructure.client.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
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
@JsonIgnoreProperties(ignoreUnknown = true)
public class EnvioReclamadoDto {

    private Long facturacionElectronicaId;
    private String estado;
    private int intentos;
    private String leaseToken;
    private OffsetDateTime leaseHasta;
    private int prioridad;
    private OffsetDateTime proximoIntento;
}
