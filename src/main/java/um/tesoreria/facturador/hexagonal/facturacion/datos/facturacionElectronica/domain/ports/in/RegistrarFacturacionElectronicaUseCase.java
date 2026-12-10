package um.tesoreria.facturador.hexagonal.facturacion.datos.facturacionElectronica.domain.ports.in;

import um.tesoreria.facturador.hexagonal.facturacion.datos.facturacionElectronica.domain.model.FacturacionElectronica;

import java.util.List;

public interface RegistrarFacturacionElectronicaUseCase {

    FacturacionElectronica registrar(FacturacionElectronica facturacionElectronica);

    List<FacturacionElectronica> registrarLote(List<FacturacionElectronica> facturaciones);

}
