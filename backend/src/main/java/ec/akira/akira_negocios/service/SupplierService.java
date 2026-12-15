package ec.akira.akira_negocios.service;

import java.util.List;

import ec.akira.akira_negocios.model.dto.supplier.SupplierRequest;
import ec.akira.akira_negocios.model.dto.supplier.SupplierResponse;

public interface SupplierService {

    List<SupplierResponse> findAll(boolean includeInactive);

    SupplierResponse findById(Long id);

    SupplierResponse create(SupplierRequest request);

    SupplierResponse update(Long id, SupplierRequest request);

    void delete(Long id);

    /**
     * Crea un proveedor solo con el nombre de la empresa y datos de contacto provisionales,
     * para completarlos despues. Devuelve su id.
     */
    Long createPending(String companyName);
}
