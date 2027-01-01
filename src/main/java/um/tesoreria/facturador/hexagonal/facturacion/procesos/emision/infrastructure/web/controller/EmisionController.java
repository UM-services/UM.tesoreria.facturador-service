package um.tesoreria.facturador.hexagonal.facturacion.procesos.emision.infrastructure.web.controller;

import um.tesoreria.facturador.configuration.security.RequierePermiso;
import feign.FeignException;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import um.tesoreria.facturador.hexagonal.facturacion.gateways.afip.domain.model.RespuestaConsultaAfip;
import um.tesoreria.facturador.hexagonal.facturacion.gateways.afip.domain.model.RespuestaFacturacionAfip;
import um.tesoreria.facturador.hexagonal.facturacion.gateways.afip.domain.model.SolicitudFacturacionAfip;
import um.tesoreria.facturador.hexagonal.facturacion.procesos.emision.application.service.EmisionService;
import um.tesoreria.facturador.hexagonal.facturacion.procesos.emision.infrastructure.web.dto.ConsultarFacturaResponseDto;
import um.tesoreria.facturador.hexagonal.facturacion.procesos.emision.infrastructure.web.dto.EmitirFacturaRequestDto;
import um.tesoreria.facturador.hexagonal.facturacion.procesos.emision.infrastructure.web.dto.EmitirFacturaResponseDto;

import java.net.ConnectException;
import java.net.SocketTimeoutException;
import java.net.UnknownHostException;

@RestController
@RequestMapping("/api/tesoreria/facturador")
@RequiredArgsConstructor
public class EmisionController {

    private final EmisionService emisionService;

    /** Endpoints legacy conservados temporalmente; el core ya no los invoca desde el scheduler. */
    @RequierePermiso("facturador.procesar")
    @GetMapping("/facturaPendientes")
    public ResponseEntity<String> facturaPendientes() {
        return ResponseEntity.ok(emisionService.facturaPendientes());
    }

    @RequierePermiso("facturador.procesar")
    @GetMapping("/facturaOne/{chequeraPagoId}")
    public ResponseEntity<String> facturaOne(@PathVariable Long chequeraPagoId) {
        return ResponseEntity.ok(emisionService.facturaOne(chequeraPagoId));
    }

    @RequierePermiso("facturador.emitir")
    @PostMapping("/emitir")
    public ResponseEntity<EmitirFacturaResponseDto> emitir(@RequestBody EmitirFacturaRequestDto request) {
        if (request == null) {
            return ResponseEntity.badRequest().body(EmitirFacturaResponseDto.builder()
                    .mensaje("Solicitud vacía").build());
        }
        try {
            RespuestaFacturacionAfip respuesta = emisionService.emitir(SolicitudFacturacionAfip.builder()
                    .tipoDocumento(request.getTipoDocumento())
                    .documento(request.getDocumento())
                    .tipoAfip(request.getTipoAfip())
                    .puntoVenta(request.getPuntoVenta())
                    .total(request.getTotal())
                    .neto(request.getNeto())
                    .idCondicionIva(request.getIdCondicionIva())
                    .build());
            return ResponseEntity.ok(EmitirFacturaResponseDto.builder()
                    .resultado(respuesta == null ? null : respuesta.getResultado())
                    .cae(respuesta == null ? null : respuesta.getCae())
                    .vencimientoCae(respuesta == null ? null : respuesta.getVencimientoCae())
                    .numeroComprobante(respuesta == null ? null : respuesta.getNumeroComprobante())
                    .build());
        } catch (RuntimeException e) {
            return ResponseEntity.status(statusFor(e)).body(EmitirFacturaResponseDto.builder()
                    .mensaje(mensaje(e)).build());
        }
    }

    @RequierePermiso("facturador.consultar")
    @GetMapping("/consultar/{tipoAfip}/{puntoVenta}/{numeroComprobante}")
    public ResponseEntity<ConsultarFacturaResponseDto> consultar(
            @PathVariable Integer tipoAfip,
            @PathVariable Integer puntoVenta,
            @PathVariable Long numeroComprobante) {
        try {
            RespuestaConsultaAfip respuesta = emisionService.consultar(tipoAfip, puntoVenta, numeroComprobante);
            return ResponseEntity.ok(ConsultarFacturaResponseDto.builder()
                    .encontrado(respuesta != null && respuesta.isEncontrado())
                    .mensaje(respuesta == null ? null : respuesta.getMensaje())
                    .numeroComprobante(respuesta == null ? null : respuesta.getNumeroComprobante())
                    .cae(respuesta == null ? null : respuesta.getCae())
                    .vencimientoCae(respuesta == null ? null : respuesta.getVencimientoCae())
                    .resultado(respuesta == null ? null : respuesta.getResultado())
                    .importe(respuesta == null ? null : respuesta.getImporte())
                    .documento(respuesta == null ? null : respuesta.getDocumento())
                    .build());
        } catch (RuntimeException e) {
            return ResponseEntity.status(statusFor(e)).build();
        }
    }

    private HttpStatus statusFor(Throwable error) {
        Throwable actual = error;
        while (actual != null) {
            if (actual instanceof SocketTimeoutException) {
                return HttpStatus.GATEWAY_TIMEOUT;
            }
            if (actual instanceof ConnectException || actual instanceof UnknownHostException) {
                return HttpStatus.SERVICE_UNAVAILABLE;
            }
            if (actual instanceof FeignException feign && feign.status() >= 400 && feign.status() < 500) {
                return HttpStatus.BAD_REQUEST;
            }
            actual = actual.getCause();
        }
        return HttpStatus.BAD_GATEWAY;
    }

    private String mensaje(Throwable e) {
        return e.getMessage() == null ? e.getClass().getSimpleName() : e.getMessage();
    }
}
