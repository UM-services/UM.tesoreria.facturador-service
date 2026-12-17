package um.tesoreria.facturador.contract;

import org.junit.jupiter.api.Test;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import um.tesoreria.facturador.hexagonal.facturacion.procesos.envio.infrastructure.scheduler.EnvioFacturacionWorker;

import java.lang.reflect.Method;

import static org.assertj.core.api.Assertions.assertThat;

/** Congela el worker de envío: componente condicionado a app.testing y su fixedDelay configurable. */
class SchedulingContractTest {

    @Test
    void elWorkerEsComponenteCondicionadoAPorAppTesting() {
        assertThat(EnvioFacturacionWorker.class.isAnnotationPresent(Component.class)).isTrue();
        ConditionalOnProperty condicion = EnvioFacturacionWorker.class
                .getAnnotation(ConditionalOnProperty.class);
        assertThat(condicion).isNotNull();
        assertThat(condicion.name()).containsExactly("app.testing");
        assertThat(condicion.havingValue()).isEqualTo("false");
        assertThat(condicion.matchIfMissing()).isTrue();
    }

    @Test
    void declaraFixedDelayConfigurableDeCincoSegundosPorDefecto() throws Exception {
        Method method = EnvioFacturacionWorker.class.getDeclaredMethod("despachar");
        Scheduled scheduled = method.getAnnotation(Scheduled.class);
        assertThat(scheduled).isNotNull();
        assertThat(scheduled.fixedDelayString())
                .isEqualTo("${tesoreria.facturacion-electronica.envio.worker-delay-ms:5000}");
        assertThat(scheduled.cron()).isEmpty();
    }

    @Test
    void laEmisionAutomaticaYaNoViveEnElFacturador() {
        try {
            Class.forName("um.tesoreria.facturador.hexagonal.facturacion.procesos.emision.infrastructure.scheduler.EmisionScheduler");
            assertThat(false).as("EmisionScheduler no debe existir en el facturador").isTrue();
        } catch (ClassNotFoundException expected) {
            assertThat(expected).isNotNull();
        }
    }
}
