package um.tesoreria.facturador.hexagonal.facturacion.datos.facturacionElectronica.domain.ports.out;

import um.tesoreria.facturador.hexagonal.facturacion.datos.facturacionElectronica.domain.model.FacturacionElectronica;

import java.util.List;
import java.util.Optional;

public interface FacturacionElectronicaRepository {

    Optional<FacturacionElectronica> findByChequeraPagoId(Long chequeraPagoId);

    Optional<FacturacionElectronica> findByFacturacionElectronicaId(Long facturacionElectronicaId);

    boolean existsByChequeraPagoId(Long chequeraPagoId);

    FacturacionElectronica registrar(FacturacionElectronica facturacionElectronica);

    List<FacturacionElectronica> registrarLote(List<FacturacionElectronica> facturaciones);

}
