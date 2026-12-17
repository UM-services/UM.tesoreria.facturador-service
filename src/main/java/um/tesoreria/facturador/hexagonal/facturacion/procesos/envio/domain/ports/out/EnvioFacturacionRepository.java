package um.tesoreria.facturador.hexagonal.facturacion.procesos.envio.domain.ports.out;

import um.tesoreria.facturador.hexagonal.facturacion.procesos.envio.domain.model.EnvioReclamado;
import um.tesoreria.facturador.hexagonal.facturacion.procesos.envio.domain.model.EstadoEnvioFacturacion;

import java.time.OffsetDateTime;
import java.util.List;

public interface EnvioFacturacionRepository {

    List<EnvioReclamado> reclamar(int lote, long leaseSegundos);

    void registrarResultado(Long facturacionElectronicaId, String leaseToken,
                            EstadoEnvioFacturacion estado, String errorCodigo,
                            String errorMensaje, OffsetDateTime proximoIntento);
}
