package um.tesoreria.facturador.hexagonal.facturacion.gateways.afip.domain.ports.in;

import um.tesoreria.facturador.hexagonal.facturacion.gateways.afip.domain.model.RespuestaConsultaAfip;

public interface ConsultarAfipUseCase {

    RespuestaConsultaAfip consultar(Integer tipoCbte, Integer puntoVenta, Long numeroComprobante);
}
