package um.tesoreria.facturador.configuration;

import lombok.Getter;
import lombok.Setter;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

/**
 * Parámetros de la emisión nocturna. Se inyectan como objeto para que la capa de aplicación
 * no dependa de anotaciones de Spring (regla de la arquitectura hexagonal).
 */
@Getter
@Setter
@Component
@ConfigurationProperties(prefix = "app.facturacion")
public class FacturacionProperties {

    /** Días hacia atrás que se revisan en busca de pagos sin factura. */
    private int diasAtras = 90;

    /** Días hacia adelante que se incluyen en la ventana. */
    private int diasAdelante = 2;

    /**
     * Facturas acumuladas por request al alta masiva de core (core acepta hasta 500).
     * Cuanto más chico, menor es la ventana de CAEs emitidos y todavía no persistidos.
     */
    private int loteSize = 50;

}
