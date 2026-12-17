package um.tesoreria.facturador.hexagonal.facturacion.procesos.envio.domain.ports.in;

import um.tesoreria.facturador.hexagonal.facturacion.procesos.envio.domain.model.ResultadoDespacho;

public interface DespacharEnviosUseCase {

    ResultadoDespacho despachar();
}
