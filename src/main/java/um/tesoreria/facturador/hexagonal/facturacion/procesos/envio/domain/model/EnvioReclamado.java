package um.tesoreria.facturador.hexagonal.facturacion.procesos.envio.domain.model;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.time.OffsetDateTime;

@Getter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class EnvioReclamado {

    private Long facturacionElectronicaId;
    private int intentos;
    private String leaseToken;
    private OffsetDateTime leaseHasta;
    private int prioridad;
}
