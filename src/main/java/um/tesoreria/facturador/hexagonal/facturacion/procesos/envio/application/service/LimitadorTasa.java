package um.tesoreria.facturador.hexagonal.facturacion.procesos.envio.application.service;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import um.tesoreria.facturador.configuration.FacturacionEnvioProperties;

import java.util.concurrent.TimeUnit;

/**
 * Espacia los envíos para no superar el ritmo configurado (por defecto 120/min).
 * Reserva un turno por llamada y espera fuera del lock.
 */
@Component
@RequiredArgsConstructor
public class LimitadorTasa {

    private static final long NANOS_POR_MINUTO = 60_000_000_000L;

    private final FacturacionEnvioProperties properties;

    private long siguienteTurnoNanos = System.nanoTime();

    public void esperarTurno() {
        int porMinuto = Math.max(1, properties.getMaxPorMinuto());
        long intervalo = Math.max(1L, NANOS_POR_MINUTO / porMinuto);
        long espera;
        synchronized (this) {
            long ahora = System.nanoTime();
            long turno = Math.max(ahora, siguienteTurnoNanos);
            espera = turno - ahora;
            siguienteTurnoNanos = turno + intervalo;
        }
        if (espera > 0) {
            try {
                TimeUnit.NANOSECONDS.sleep(espera);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
        }
    }
}
