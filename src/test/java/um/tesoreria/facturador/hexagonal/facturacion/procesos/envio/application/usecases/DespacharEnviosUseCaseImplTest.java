package um.tesoreria.facturador.hexagonal.facturacion.procesos.envio.application.usecases;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import um.tesoreria.facturador.configuration.FacturacionEnvioProperties;
import um.tesoreria.facturador.hexagonal.facturacion.procesos.envio.application.service.LimitadorTasa;
import um.tesoreria.facturador.hexagonal.facturacion.procesos.envio.domain.model.EnvioReclamado;
import um.tesoreria.facturador.hexagonal.facturacion.procesos.envio.domain.model.EstadoEnvioFacturacion;
import um.tesoreria.facturador.hexagonal.facturacion.procesos.envio.domain.model.ResultadoDespacho;
import um.tesoreria.facturador.hexagonal.facturacion.procesos.envio.domain.model.ResultadoEnvioRemoto;
import um.tesoreria.facturador.hexagonal.facturacion.procesos.envio.domain.ports.out.EnvioFacturacionRepository;
import um.tesoreria.facturador.hexagonal.facturacion.procesos.envio.domain.ports.out.ReciboEnvioGateway;

import java.time.Duration;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class DespacharEnviosUseCaseImplTest {

    @Mock
    private EnvioFacturacionRepository repository;
    @Mock
    private ReciboEnvioGateway gateway;
    @Mock
    private LimitadorTasa limitadorTasa;

    private FacturacionEnvioProperties properties;
    private DespacharEnviosUseCaseImpl useCase;

    @BeforeEach
    void setUp() {
        properties = new FacturacionEnvioProperties();
        properties.setConcurrencia(2);
        properties.setLote(2);
        properties.setMaxIntentos(8);
        useCase = new DespacharEnviosUseCaseImpl(repository, gateway, properties, limitadorTasa);
    }

    @Test
    void noHaceNadaSiEstaDeshabilitado() {
        properties.setEnabled(false);

        ResultadoDespacho resultado = useCase.despachar();

        assertThat(resultado.getReclamados()).isZero();
        verifyNoInteractions(repository, gateway, limitadorTasa);
    }

    @Test
    void reclamaYRegistraEnviado() {
        when(repository.reclamar(2, 300L)).thenReturn(List.of(envio(10L, 1, "token-a")));
        when(gateway.enviar(10L)).thenReturn(ResultadoEnvioRemoto.enviado());

        ResultadoDespacho resultado = useCase.despachar();

        assertThat(resultado.getReclamados()).isEqualTo(1);
        assertThat(resultado.getEnviados()).isEqualTo(1);
        assertThat(resultado.getErroresTransitorios()).isZero();
        assertThat(resultado.getErroresDefinitivos()).isZero();
        verify(repository).registrarResultado(eq(10L), eq("token-a"),
                eq(EstadoEnvioFacturacion.ENVIADA), isNull(), isNull(), isNull());
        verify(limitadorTasa).esperarTurno();
    }

    @Test
    void registraErrorDefinitivoSinReintento() {
        when(repository.reclamar(2, 300L)).thenReturn(List.of(envio(11L, 1, "token-b")));
        when(gateway.enviar(11L))
                .thenReturn(ResultadoEnvioRemoto.permanente("SIN_EMAIL", "Sin e-mails para ENVIAR"));

        ResultadoDespacho resultado = useCase.despachar();

        assertThat(resultado.getErroresDefinitivos()).isEqualTo(1);
        verify(repository).registrarResultado(11L, "token-b",
                EstadoEnvioFacturacion.ERROR_DEFINITIVO, "SIN_EMAIL", "Sin e-mails para ENVIAR", null);
    }

    @Test
    void programaBackoffParaErrorTransitorio() {
        when(repository.reclamar(2, 300L)).thenReturn(List.of(envio(12L, 1, "token-c")));
        when(gateway.enviar(12L))
                .thenReturn(ResultadoEnvioRemoto.transitorio("SMTP_ERROR", "timeout"));

        ResultadoDespacho resultado = useCase.despachar();

        assertThat(resultado.getErroresTransitorios()).isEqualTo(1);
        ArgumentCaptor<OffsetDateTime> proximo = ArgumentCaptor.forClass(OffsetDateTime.class);
        verify(repository).registrarResultado(eq(12L), eq("token-c"),
                eq(EstadoEnvioFacturacion.ERROR_TRANSITORIO), eq("SMTP_ERROR"), eq("timeout"),
                proximo.capture());
        Duration espera = Duration.between(OffsetDateTime.now(ZoneOffset.UTC), proximo.getValue());
        assertThat(espera).isBetween(Duration.ofSeconds(30), Duration.ofMinutes(2));
    }

    @Test
    void agotaIntentosYConvierteEnErrorDefinitivo() {
        properties.setMaxIntentos(3);
        when(repository.reclamar(2, 300L)).thenReturn(List.of(envio(13L, 3, "token-d")));
        when(gateway.enviar(13L))
                .thenReturn(ResultadoEnvioRemoto.transitorio("SMTP_ERROR", "550"));

        useCase.despachar();

        verify(repository).registrarResultado(eq(13L), eq("token-d"),
                eq(EstadoEnvioFacturacion.ERROR_DEFINITIVO), eq("REINTENTOS_AGOTADOS"),
                any(String.class), isNull());
    }

    @Test
    void clasificaExcepcionDelSenderComoTransitoria() {
        when(repository.reclamar(2, 300L)).thenReturn(List.of(envio(14L, 1, "token-e")));
        when(gateway.enviar(14L)).thenThrow(new RuntimeException("conexión rechazada"));

        ResultadoDespacho resultado = useCase.despachar();

        assertThat(resultado.getErroresTransitorios()).isEqualTo(1);
        verify(repository).registrarResultado(eq(14L), eq("token-e"),
                eq(EstadoEnvioFacturacion.ERROR_TRANSITORIO), eq("SENDER_NO_DISPONIBLE"),
                eq("conexión rechazada"), any(OffsetDateTime.class));
    }

    @Test
    void siCoreNoPermiteReclamarNoLlamaAlSender() {
        when(repository.reclamar(2, 300L)).thenThrow(new RuntimeException("core caído"));

        ResultadoDespacho resultado = useCase.despachar();

        assertThat(resultado.getReclamados()).isZero();
        verify(gateway, never()).enviar(anyLong());
    }

    @Test
    void unFalloAlRegistrarNoRompeElLote() {
        when(repository.reclamar(2, 300L)).thenReturn(List.of(envio(15L, 1, "token-f")));
        when(gateway.enviar(15L)).thenReturn(ResultadoEnvioRemoto.enviado());
        doThrow(new RuntimeException("409 lease perdido")).when(repository)
                .registrarResultado(eq(15L), eq("token-f"), eq(EstadoEnvioFacturacion.ENVIADA),
                        isNull(), isNull(), isNull());

        ResultadoDespacho resultado = useCase.despachar();

        assertThat(resultado.getReclamados()).isEqualTo(1);
        assertThat(resultado.getEnviados()).isEqualTo(1);
    }

    private EnvioReclamado envio(Long id, int intentos, String token) {
        return EnvioReclamado.builder()
                .facturacionElectronicaId(id)
                .intentos(intentos)
                .leaseToken(token)
                .build();
    }
}
