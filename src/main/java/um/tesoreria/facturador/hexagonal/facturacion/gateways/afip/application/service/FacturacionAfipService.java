package um.tesoreria.facturador.hexagonal.facturacion.gateways.afip.application.service;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import um.tesoreria.facturador.hexagonal.facturacion.gateways.afip.domain.model.RespuestaConsultaAfip;
import um.tesoreria.facturador.hexagonal.facturacion.gateways.afip.domain.model.RespuestaFacturacionAfip;
import um.tesoreria.facturador.hexagonal.facturacion.gateways.afip.domain.model.SolicitudFacturacionAfip;
import um.tesoreria.facturador.hexagonal.facturacion.gateways.afip.domain.ports.in.ConsultarAfipUseCase;
import um.tesoreria.facturador.hexagonal.facturacion.gateways.afip.domain.ports.in.FacturarAfipUseCase;
import um.tesoreria.facturador.hexagonal.facturacion.gateways.afip.domain.ports.in.TestAfipUseCase;

@Service
@RequiredArgsConstructor
public class FacturacionAfipService {

    private final TestAfipUseCase testAfipUseCase;
    private final FacturarAfipUseCase facturarAfipUseCase;
    private final ConsultarAfipUseCase consultarAfipUseCase;

    public String test() {
        return testAfipUseCase.test();
    }

    public RespuestaFacturacionAfip facturar(SolicitudFacturacionAfip solicitud) {
        return facturarAfipUseCase.facturar(solicitud);
    }

    public RespuestaConsultaAfip consultar(Integer tipoCbte, Integer puntoVenta, Long numeroComprobante) {
        return consultarAfipUseCase.consultar(tipoCbte, puntoVenta, numeroComprobante);
    }

}
