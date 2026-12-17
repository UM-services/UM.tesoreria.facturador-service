package um.tesoreria.facturador.hexagonal.facturacion.procesos.envio.domain.model;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Getter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ResultadoDespacho {

    private int reclamados;
    private int enviados;
    private int erroresTransitorios;
    private int erroresDefinitivos;

    public static ResultadoDespacho vacio() {
        return new ResultadoDespacho(0, 0, 0, 0);
    }
}
