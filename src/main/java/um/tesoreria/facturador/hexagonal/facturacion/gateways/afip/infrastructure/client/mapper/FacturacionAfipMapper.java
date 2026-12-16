package um.tesoreria.facturador.hexagonal.facturacion.gateways.afip.infrastructure.client.mapper;

import org.springframework.stereotype.Component;
import um.tesoreria.facturador.hexagonal.facturacion.gateways.afip.domain.model.RespuestaConsultaAfip;
import um.tesoreria.facturador.hexagonal.facturacion.gateways.afip.domain.model.RespuestaFacturacionAfip;
import um.tesoreria.facturador.hexagonal.facturacion.gateways.afip.domain.model.SolicitudFacturacionAfip;
import um.tesoreria.facturador.hexagonal.facturacion.gateways.afip.infrastructure.client.dto.ConsultaAfipResponse;
import um.tesoreria.facturador.hexagonal.facturacion.gateways.afip.infrastructure.client.dto.FacturacionAfipDto;

import java.math.BigDecimal;
import java.util.Map;

@Component
public class FacturacionAfipMapper {

    public FacturacionAfipDto toDto(SolicitudFacturacionAfip solicitud) {
        if (solicitud == null) return null;

        var builder = FacturacionAfipDto.builder()
                .tipoDocumento(solicitud.getTipoDocumento())
                .documento(solicitud.getDocumento())
                .tipoAfip(solicitud.getTipoAfip())
                .puntoVenta(solicitud.getPuntoVenta())
                .idCondicionIva(solicitud.getIdCondicionIva());

        if (solicitud.getTotal() != null) builder.total(solicitud.getTotal());
        if (solicitud.getNeto() != null) builder.neto(solicitud.getNeto());

        return builder.build();
    }

    public RespuestaFacturacionAfip toDomain(FacturacionAfipDto dto) {
        if (dto == null) return null;

        var builder = RespuestaFacturacionAfip.builder();
        if (dto.getResultado() != null) builder.resultado(dto.getResultado());
        if (dto.getCae() != null) builder.cae(dto.getCae());
        if (dto.getVencimientoCae() != null) builder.vencimientoCae(dto.getVencimientoCae());
        if (dto.getNumeroComprobante() != null) builder.numeroComprobante(dto.getNumeroComprobante());

        return builder.build();
    }

    public RespuestaConsultaAfip toDomain(ConsultaAfipResponse dto) {
        if (dto == null) {
            return RespuestaConsultaAfip.builder()
                    .encontrado(false)
                    .mensaje("Sin respuesta del servicio de consulta AFIP")
                    .build();
        }
        Map<String, Object> factura = dto.getFactura();
        boolean encontrado = factura != null && !factura.isEmpty();
        if (!encontrado) {
            return RespuestaConsultaAfip.builder()
                    .encontrado(false)
                    .mensaje(dto.getMensaje())
                    .build();
        }
        return RespuestaConsultaAfip.builder()
                .encontrado(true)
                .mensaje(dto.getMensaje())
                .numeroComprobante(primerLong(factura, "cbte_nro", "cbt_desde", "cbt_hasta"))
                .cae(texto(factura, "cae"))
                .vencimientoCae(texto(factura, "fch_venc_cae"))
                .resultado(texto(factura, "resultado"))
                .importe(decimal(factura, "imp_total"))
                .documento(texto(factura, "nro_doc"))
                .build();
    }

    private String texto(Map<String, Object> map, String key) {
        Object value = map.get(key);
        return value == null ? null : String.valueOf(value);
    }

    private Long primerLong(Map<String, Object> map, String... keys) {
        for (String key : keys) {
            Object value = map.get(key);
            if (value instanceof Number number) {
                return number.longValue();
            }
            if (value != null) {
                try {
                    return Long.parseLong(String.valueOf(value).trim());
                } catch (NumberFormatException ignored) {
                    // continuar con la siguiente clave
                }
            }
        }
        return null;
    }

    private BigDecimal decimal(Map<String, Object> map, String key) {
        Object value = map.get(key);
        if (value == null) {
            return null;
        }
        try {
            return new BigDecimal(String.valueOf(value).trim());
        } catch (NumberFormatException e) {
            return null;
        }
    }

}
