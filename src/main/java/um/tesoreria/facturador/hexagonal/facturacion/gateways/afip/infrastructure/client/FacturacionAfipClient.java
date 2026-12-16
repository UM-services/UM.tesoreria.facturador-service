package um.tesoreria.facturador.hexagonal.facturacion.gateways.afip.infrastructure.client;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PathVariable;
import um.tesoreria.facturador.hexagonal.facturacion.gateways.afip.infrastructure.client.dto.ConsultaAfipResponse;
import um.tesoreria.facturador.hexagonal.facturacion.gateways.afip.infrastructure.client.dto.FacturacionAfipDto;

@FeignClient("pyafipws-service/api/afipws")
public interface FacturacionAfipClient {

    @GetMapping("/test")
    String test();

    @PostMapping("/facturador")
    FacturacionAfipDto facturador(FacturacionAfipDto facturacionDto);

    @GetMapping("/consulta_comprobante?tipo_cbte={tipoCbte}&punto_vta={puntoVenta}&cbte_nro={cbteNro}")
    ConsultaAfipResponse consultar(@PathVariable("tipoCbte") Integer tipoCbte,
                                   @PathVariable("puntoVenta") Integer puntoVenta,
                                   @PathVariable("cbteNro") Long numeroComprobante);

}
