package um.tesoreria.facturador.hexagonal.facturacion.procesos.emision.infrastructure.web.dto;

import com.fasterxml.jackson.annotation.JsonInclude;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;

@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
@JsonInclude(JsonInclude.Include.NON_NULL)
public class ConsultarFacturaResponseDto {

    private boolean encontrado;
    private String mensaje;
    private Long numeroComprobante;
    private String cae;
    private String vencimientoCae;
    private String resultado;
    private BigDecimal importe;
    private String documento;
}
