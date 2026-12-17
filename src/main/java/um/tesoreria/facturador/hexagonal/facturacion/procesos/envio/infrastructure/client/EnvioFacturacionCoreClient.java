package um.tesoreria.facturador.hexagonal.facturacion.procesos.envio.infrastructure.client;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import um.tesoreria.facturador.hexagonal.facturacion.procesos.envio.infrastructure.client.dto.EnvioReclamadoDto;
import um.tesoreria.facturador.hexagonal.facturacion.procesos.envio.infrastructure.client.dto.ReclamarEnviosRequestDto;
import um.tesoreria.facturador.hexagonal.facturacion.procesos.envio.infrastructure.client.dto.RegistrarResultadoEnvioRequestDto;

import java.util.List;

@FeignClient(name = "tesoreria-core-service/api/tesoreria/core/chequera/facturacionElectronica/envio",
        contextId = "envioFacturacionCoreClient")
public interface EnvioFacturacionCoreClient {

    @PostMapping("/reclamar")
    List<EnvioReclamadoDto> reclamar(@RequestBody ReclamarEnviosRequestDto request);

    @PostMapping("/{facturacionElectronicaId}/resultado")
    void registrarResultado(@PathVariable("facturacionElectronicaId") Long facturacionElectronicaId,
                            @RequestBody RegistrarResultadoEnvioRequestDto request);
}
