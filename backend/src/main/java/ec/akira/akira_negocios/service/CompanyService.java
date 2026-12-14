package ec.akira.akira_negocios.service;

import ec.akira.akira_negocios.model.dto.company.CompanyRequest;
import ec.akira.akira_negocios.model.dto.company.CompanyResponse;
import ec.akira.akira_negocios.model.entity.Company;

public interface CompanyService {

    CompanyResponse get();

    /** Crea la empresa si no existe, o la actualiza. */
    CompanyResponse save(CompanyRequest request);

    /** Empresa configurada; falla con 422 si aun no existe. */
    Company requireCompany();
}
