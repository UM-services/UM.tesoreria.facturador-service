package um.tesoreria.facturador.hexagonal.facturacion.procesos.emision.application.usecases;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;
import um.tesoreria.facturador.configuration.FacturacionProperties;
import um.tesoreria.facturador.hexagonal.facturacion.datos.chequeraPago.application.service.ChequeraPagoService;
import um.tesoreria.facturador.hexagonal.facturacion.datos.chequeraPago.domain.model.ChequeraPago;
import um.tesoreria.facturador.hexagonal.facturacion.datos.comprobante.application.service.ComprobanteService;
import um.tesoreria.facturador.hexagonal.facturacion.datos.comprobante.domain.model.Comprobante;
import um.tesoreria.facturador.hexagonal.facturacion.datos.facturacionElectronica.application.service.FacturacionElectronicaService;
import um.tesoreria.facturador.hexagonal.facturacion.datos.facturacionElectronica.domain.model.FacturacionElectronica;
import um.tesoreria.facturador.hexagonal.facturacion.procesos.emision.domain.ports.in.FacturarCuotaUseCase;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.ArgumentMatchers.anyMap;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class FacturarPendientesUseCaseImplTest {

    @Mock
    private ChequeraPagoService chequeraPagoService;
    @Mock
    private FacturarCuotaUseCase facturarCuotaUseCase;
    @Mock
    private ComprobanteService comprobanteService;
    @Mock
    private FacturacionElectronicaService facturacionElectronicaService;
    @Mock
    private FacturacionProperties facturacionProperties;

    @InjectMocks
    private FacturarPendientesUseCaseImpl useCase;

    @BeforeEach
    void configurarVentana() {
        when(facturacionProperties.getDiasAtras()).thenReturn(90);
        when(facturacionProperties.getDiasAdelante()).thenReturn(2);
        when(facturacionProperties.getLoteSize()).thenReturn(100);
    }

    @Test
    void sinPendientesNoConsultaComprobanteNiEmite() {
        when(chequeraPagoService.getPendientes(any(OffsetDateTime.class), any(OffsetDateTime.class)))
                .thenReturn(List.of());

        assertThat(useCase.facturarPendientes()).isEqualTo("Fin proceso");

        verify(chequeraPagoService, times(1))
                .getPendientes(any(OffsetDateTime.class), any(OffsetDateTime.class));
        verify(comprobanteService, never()).getById(any());
        verify(facturarCuotaUseCase, never()).emitir(any(), any(), anyMap());
    }

    @Test
    void consultaUnSoloRangoDeNoventaDiasYEmiteEnLote() {
        var pago = pago(100L);
        when(chequeraPagoService.getPendientes(any(OffsetDateTime.class), any(OffsetDateTime.class)))
                .thenReturn(List.of(pago));
        when(comprobanteService.getById(14)).thenReturn(comprobante(1));
        when(facturarCuotaUseCase.emitir(eq(pago), any(), anyMap())).thenReturn(factura(100L));
        when(facturacionElectronicaService.registrarLote(anyList()))
                .thenAnswer(invocation -> invocation.getArgument(0));

        assertThat(useCase.facturarPendientes()).isEqualTo("Fin proceso");

        ArgumentCaptor<OffsetDateTime> desde = ArgumentCaptor.forClass(OffsetDateTime.class);
        ArgumentCaptor<OffsetDateTime> hasta = ArgumentCaptor.forClass(OffsetDateTime.class);
        verify(chequeraPagoService).getPendientes(desde.capture(), hasta.capture());
        assertThat(hasta.getValue()).isAfter(desde.getValue());

        verify(facturacionElectronicaService, times(1)).registrarLote(anyList());
        verify(facturacionElectronicaService, never()).registrar(any());
    }

    @Test
    void parteElRegistroEnBloquesDelTamanioConfigurado() {
        when(facturacionProperties.getLoteSize()).thenReturn(2);
        when(chequeraPagoService.getPendientes(any(OffsetDateTime.class), any(OffsetDateTime.class)))
                .thenReturn(List.of(pago(1L), pago(2L), pago(3L)));
        when(comprobanteService.getById(14)).thenReturn(comprobante(1));
        when(facturarCuotaUseCase.emitir(any(), any(), anyMap()))
                .thenAnswer(invocation -> factura(((ChequeraPago) invocation.getArgument(0)).getChequeraPagoId()));
        when(facturacionElectronicaService.registrarLote(anyList()))
                .thenAnswer(invocation -> invocation.getArgument(0));

        useCase.facturarPendientes();

        verify(facturacionElectronicaService, times(2)).registrarLote(anyList());
    }

    @Test
    void siElLoteFallaReintentaCadaFacturaPorSeparado() {
        when(chequeraPagoService.getPendientes(any(OffsetDateTime.class), any(OffsetDateTime.class)))
                .thenReturn(List.of(pago(1L), pago(2L)));
        when(comprobanteService.getById(14)).thenReturn(comprobante(1));
        when(facturarCuotaUseCase.emitir(any(), any(), anyMap()))
                .thenAnswer(invocation -> factura(((ChequeraPago) invocation.getArgument(0)).getChequeraPagoId()));
        when(facturacionElectronicaService.registrarLote(anyList()))
                .thenThrow(new IllegalStateException("core no disponible"));

        assertThat(useCase.facturarPendientes()).isEqualTo("Fin proceso");

        verify(facturacionElectronicaService, times(2)).registrar(any());
    }

    @Test
    void noEmiteSiElComprobanteNoFacturaElectronicamente() {
        when(chequeraPagoService.getPendientes(any(OffsetDateTime.class), any(OffsetDateTime.class)))
                .thenReturn(List.of(pago(1L)));
        when(comprobanteService.getById(14)).thenReturn(comprobante(0));

        assertThat(useCase.facturarPendientes()).isEqualTo("Fin proceso");

        verify(facturarCuotaUseCase, never()).emitir(any(), any(), anyMap());
    }

    private ChequeraPago pago(Long id) {
        return ChequeraPago.builder()
                .chequeraPagoId(id)
                .importe(new BigDecimal("1234.50"))
                .build();
    }

    private Comprobante comprobante(int facturacionElectronica) {
        return Comprobante.builder()
                .comprobanteId(14)
                .facturacionElectronica((byte) facturacionElectronica)
                .build();
    }

    private FacturacionElectronica factura(Long chequeraPagoId) {
        return FacturacionElectronica.builder()
                .chequeraPagoId(chequeraPagoId)
                .cae("75123456789012")
                .build();
    }

}
