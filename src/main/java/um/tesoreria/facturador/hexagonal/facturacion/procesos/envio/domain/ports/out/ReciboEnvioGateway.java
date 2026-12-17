package um.tesoreria.facturador.hexagonal.facturacion.procesos.envio.domain.ports.out;

import um.tesoreria.facturador.hexagonal.facturacion.procesos.envio.domain.model.ResultadoEnvioRemoto;

public interface ReciboEnvioGateway {

    ResultadoEnvioRemoto enviar(Long facturacionElectronicaId);
}
