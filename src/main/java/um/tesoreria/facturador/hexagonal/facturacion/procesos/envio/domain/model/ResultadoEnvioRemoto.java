package um.tesoreria.facturador.hexagonal.facturacion.procesos.envio.domain.model;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Getter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ResultadoEnvioRemoto {

    private TipoResultadoEnvio tipo;
    private String codigo;
    private String mensaje;

    public static ResultadoEnvioRemoto enviado() {
        return new ResultadoEnvioRemoto(TipoResultadoEnvio.ENVIADO, null, null);
    }

    public static ResultadoEnvioRemoto transitorio(String codigo, String mensaje) {
        return new ResultadoEnvioRemoto(TipoResultadoEnvio.ERROR_TRANSITORIO, codigo, mensaje);
    }

    public static ResultadoEnvioRemoto permanente(String codigo, String mensaje) {
        return new ResultadoEnvioRemoto(TipoResultadoEnvio.ERROR_PERMANENTE, codigo, mensaje);
    }
}
