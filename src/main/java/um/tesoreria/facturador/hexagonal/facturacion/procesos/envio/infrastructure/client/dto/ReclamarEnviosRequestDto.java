package um.tesoreria.facturador.hexagonal.facturacion.procesos.envio.infrastructure.client.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ReclamarEnviosRequestDto {

    private Integer lote;
    private Long leaseSegundos;
}
