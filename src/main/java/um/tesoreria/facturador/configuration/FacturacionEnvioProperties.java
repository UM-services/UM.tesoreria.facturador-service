package um.tesoreria.facturador.configuration;

import lombok.Getter;
import lombok.Setter;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;

@Getter
@Setter
@Component
@ConfigurationProperties(prefix = "tesoreria.facturacion-electronica.envio")
public class FacturacionEnvioProperties {

    private boolean enabled = true;
    private long workerDelayMs = 5000L;
    private int lote = 50;
    private int concurrencia = 4;
    private int maxPorMinuto = 120;
    private long leaseSegundos = 300L;
    private int maxIntentos = 8;
    private List<Long> backoffMinutos = new ArrayList<>(List.of(1L, 5L, 15L, 60L, 360L, 720L, 1440L));

    public long backoffMinutosPara(int intento) {
        if (backoffMinutos == null || backoffMinutos.isEmpty()) {
            return 1L;
        }
        int indice = Math.max(0, Math.min(Math.max(1, intento) - 1, backoffMinutos.size() - 1));
        return backoffMinutos.get(indice);
    }
}
