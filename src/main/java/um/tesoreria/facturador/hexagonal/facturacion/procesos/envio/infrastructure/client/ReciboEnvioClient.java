package um.tesoreria.facturador.hexagonal.facturacion.procesos.envio.infrastructure.client;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import um.tesoreria.facturador.hexagonal.facturacion.procesos.envio.infrastructure.client.dto.ResultadoEnvioReciboDto;

@FeignClient(name = "tesoreria-sender-service/api/tesoreria/sender/recibo",
        contextId = "reciboEnvioClient")
public interface ReciboEnvioClient {

    @PostMapping("/enviar/{facturacionElectronicaId}")
    ResultadoEnvioReciboDto enviar(@PathVariable("facturacionElectronicaId") Long facturacionElectronicaId);
}
