package um.tesoreria.facturador.hexagonal.facturacion.procesos.emision.domain.ports.in;

import um.tesoreria.facturador.hexagonal.facturacion.datos.chequeraFacturacionElectronica.domain.model.ChequeraFacturacionElectronica;
import um.tesoreria.facturador.hexagonal.facturacion.datos.chequeraPago.domain.model.ChequeraPago;
import um.tesoreria.facturador.hexagonal.facturacion.datos.comprobante.domain.model.Comprobante;
import um.tesoreria.facturador.hexagonal.facturacion.datos.facturacionElectronica.domain.model.FacturacionElectronica;

import java.util.Map;
import java.util.Optional;

public interface FacturarCuotaUseCase {

    /**
     * Emite en AFIP y persiste la factura (camino individual).
     */
    boolean facturarCuota(ChequeraPago chequeraPago);

    /**
     * Emite en AFIP y devuelve la factura sin persistirla, para que el proceso masivo la
     * acumule y la registre en lote. Devuelve {@code null} si no corresponde emitir o si
     * AFIP no autorizó el comprobante.
     *
     * <p>{@code comprobante} y {@code chequeras} se resuelven una vez por corrida; el cache
     * de chequeras guarda también los "no existe" para no repetir el GET.</p>
     */
    FacturacionElectronica emitir(ChequeraPago chequeraPago, Comprobante comprobante,
                                  Map<Long, Optional<ChequeraFacturacionElectronica>> chequeras);

}
