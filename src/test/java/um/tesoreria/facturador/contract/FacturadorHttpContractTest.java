package um.tesoreria.facturador.contract;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import um.tesoreria.facturador.hexagonal.facturacion.gateways.afip.domain.model.RespuestaConsultaAfip;
import um.tesoreria.facturador.hexagonal.facturacion.gateways.afip.domain.model.RespuestaFacturacionAfip;
import um.tesoreria.facturador.hexagonal.facturacion.gateways.afip.domain.model.SolicitudFacturacionAfip;
import um.tesoreria.facturador.hexagonal.facturacion.procesos.emision.application.service.EmisionService;
import um.tesoreria.facturador.hexagonal.facturacion.procesos.emision.infrastructure.web.controller.EmisionController;

import java.lang.reflect.Method;
import java.util.Arrays;
import java.util.Map;
import java.util.stream.Collectors;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** Contrato HTTP del facturador como gateway AFIP; el envío de recibos ya no vive acá. */
class FacturadorHttpContractTest {

    private static final String BASE = "/api/tesoreria/facturador";

    private EmisionService emisionService;
    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        emisionService = mock(EmisionService.class);
        mockMvc = MockMvcBuilders.standaloneSetup(new EmisionController(emisionService)).build();
    }

    @Test
    void declaraSoloElControladorDeEmisionConSusRutas() {
        assertThat(EmisionController.class.isAnnotationPresent(RestController.class)).isTrue();
        assertThat(EmisionController.class.getAnnotation(RequestMapping.class).value()).containsExactly(BASE);

        Map<String, String> rutas = Arrays.stream(EmisionController.class.getDeclaredMethods())
                .filter(method -> method.isAnnotationPresent(GetMapping.class))
                .collect(Collectors.toMap(Method::getName,
                        method -> method.getAnnotation(GetMapping.class).value()[0]));
        assertThat(rutas).containsEntry("facturaPendientes", "/facturaPendientes")
                .containsEntry("facturaOne", "/facturaOne/{chequeraPagoId}")
                .containsEntry("consultar", "/consultar/{tipoAfip}/{puntoVenta}/{numeroComprobante}");
        assertThat(rutas).hasSize(3);
    }

    @Test
    void facturaPendientesDevuelveElCuerpoLiteral() throws Exception {
        when(emisionService.facturaPendientes()).thenReturn("Fin proceso");

        mockMvc.perform(get(BASE + "/facturaPendientes"))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith("text/plain"))
                .andExpect(content().string("Fin proceso"));
        verify(emisionService).facturaPendientes();
    }

    @Test
    void facturaOneDevuelveElCuerpoLiteralYPasaElId() throws Exception {
        when(emisionService.facturaOne(17L)).thenReturn("Facturado Ok");

        mockMvc.perform(get(BASE + "/facturaOne/17"))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith("text/plain"))
                .andExpect(content().string("Facturado Ok"));
        verify(emisionService).facturaOne(17L);
    }

    @Test
    void emitirDevuelveLaRespuestaNormalizadaDeAfip() throws Exception {
        when(emisionService.emitir(org.mockito.ArgumentMatchers.any(SolicitudFacturacionAfip.class)))
                .thenReturn(RespuestaFacturacionAfip.builder()
                        .resultado("A")
                        .cae("75123456789012")
                        .vencimientoCae("20261231")
                        .numeroComprobante(77L)
                        .build());

        mockMvc.perform(post(BASE + "/emitir")
                        .contentType("application/json")
                        .content("""
                                {"tipo_documento":96,"documento":"49787865","tipo_afip":15,
                                 "punto_venta":5,"total":216770.00,"neto":216770.00,"id_condicion_iva":5}
                                """))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith("application/json"))
                .andExpect(content().json("""
                        {"resultado":"A","cae":"75123456789012","vencimiento_cae":"20261231","numero_comprobante":77}
                        """, true));
    }

    @Test
    void consultarDevuelveLosDatosNormalizados() throws Exception {
        when(emisionService.consultar(15, 5, 77L))
                .thenReturn(RespuestaConsultaAfip.builder()
                        .encontrado(true)
                        .mensaje("Comprobante encontrado.")
                        .numeroComprobante(77L)
                        .cae("75123456789012")
                        .vencimientoCae("20261231")
                        .resultado("A")
                        .importe(new java.math.BigDecimal("216770.00"))
                        .documento("49787865")
                        .build());

        mockMvc.perform(get(BASE + "/consultar/15/5/77"))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith("application/json"))
                .andExpect(content().json("""
                        {"encontrado":true,"mensaje":"Comprobante encontrado.","numeroComprobante":77,
                         "cae":"75123456789012","vencimientoCae":"20261231","resultado":"A",
                         "importe":216770.00,"documento":"49787865"}
                        """, true));
    }
}
