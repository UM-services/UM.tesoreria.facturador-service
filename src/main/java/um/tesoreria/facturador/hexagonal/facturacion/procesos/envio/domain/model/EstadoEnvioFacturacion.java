package um.tesoreria.facturador.hexagonal.facturacion.procesos.envio.domain.model;

public enum EstadoEnvioFacturacion {
    PENDIENTE,
    ENVIANDO,
    ENVIADA,
    ERROR_TRANSITORIO,
    ERROR_DEFINITIVO
}
