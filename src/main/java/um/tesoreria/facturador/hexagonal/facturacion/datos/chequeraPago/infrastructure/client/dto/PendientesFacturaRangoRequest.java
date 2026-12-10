package um.tesoreria.facturador.hexagonal.facturacion.datos.chequeraPago.infrastructure.client.dto;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.OffsetDateTime;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class PendientesFacturaRangoRequest {

    private OffsetDateTime fechaDesde;
    private OffsetDateTime fechaHasta;

}
