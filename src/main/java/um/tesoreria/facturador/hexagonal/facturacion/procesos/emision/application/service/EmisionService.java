package um.tesoreria.facturador.hexagonal.facturacion.procesos.emision.application.service;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import um.tesoreria.facturador.hexagonal.facturacion.gateways.afip.application.service.FacturacionAfipService;
import um.tesoreria.facturador.hexagonal.facturacion.gateways.afip.domain.model.RespuestaConsultaAfip;
import um.tesoreria.facturador.hexagonal.facturacion.gateways.afip.domain.model.RespuestaFacturacionAfip;
import um.tesoreria.facturador.hexagonal.facturacion.gateways.afip.domain.model.SolicitudFacturacionAfip;
import um.tesoreria.facturador.hexagonal.facturacion.procesos.emision.domain.ports.in.FacturarPagoUseCase;
import um.tesoreria.facturador.hexagonal.facturacion.procesos.emision.domain.ports.in.FacturarPendientesUseCase;

@Service
@RequiredArgsConstructor
public class EmisionService {

    private final FacturarPendientesUseCase facturarPendientesUseCase;
    private final FacturarPagoUseCase facturarPagoUseCase;
    private final FacturacionAfipService facturacionAfipService;

    public String facturaPendientes() {
        return facturarPendientesUseCase.facturarPendientes();
    }

    public String facturaOne(Long chequeraPagoId) {
        return facturarPagoUseCase.facturarPago(chequeraPagoId);
    }

    public RespuestaFacturacionAfip emitir(SolicitudFacturacionAfip solicitud) {
        return facturacionAfipService.facturar(solicitud);
    }

    public RespuestaConsultaAfip consultar(Integer tipoCbte, Integer puntoVenta, Long numeroComprobante) {
        return facturacionAfipService.consultar(tipoCbte, puntoVenta, numeroComprobante);
    }
}
