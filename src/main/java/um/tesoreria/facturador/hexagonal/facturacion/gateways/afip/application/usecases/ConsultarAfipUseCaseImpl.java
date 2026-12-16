package um.tesoreria.facturador.hexagonal.facturacion.gateways.afip.application.usecases;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import um.tesoreria.facturador.hexagonal.facturacion.gateways.afip.domain.model.RespuestaConsultaAfip;
import um.tesoreria.facturador.hexagonal.facturacion.gateways.afip.domain.ports.in.ConsultarAfipUseCase;
import um.tesoreria.facturador.hexagonal.facturacion.gateways.afip.domain.ports.out.FacturacionAfipRepository;

@Component
@RequiredArgsConstructor
public class ConsultarAfipUseCaseImpl implements ConsultarAfipUseCase {

    private final FacturacionAfipRepository facturacionAfipRepository;

    @Override
    public RespuestaConsultaAfip consultar(Integer tipoCbte, Integer puntoVenta, Long numeroComprobante) {
        return facturacionAfipRepository.consultar(tipoCbte, puntoVenta, numeroComprobante);
    }
}
