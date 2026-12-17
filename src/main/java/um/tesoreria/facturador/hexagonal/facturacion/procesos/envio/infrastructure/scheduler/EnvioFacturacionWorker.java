package um.tesoreria.facturador.hexagonal.facturacion.procesos.envio.infrastructure.scheduler;

import lombok.RequiredArgsConstructor;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import um.tesoreria.facturador.hexagonal.facturacion.procesos.envio.domain.ports.in.DespacharEnviosUseCase;

@Component
@ConditionalOnProperty(name = "app.testing", havingValue = "false", matchIfMissing = true)
@RequiredArgsConstructor
public class EnvioFacturacionWorker {

    private final DespacharEnviosUseCase despacharEnviosUseCase;

    @Scheduled(fixedDelayString = "${tesoreria.facturacion-electronica.envio.worker-delay-ms:5000}")
    public void despachar() {
        despacharEnviosUseCase.despachar();
    }
}
