package ec.akira.akira_negocios.model.dto.supplier;

import ec.akira.akira_negocios.model.dto.person.PersonResponse;

public record SupplierResponse(Long supplierId, String companyName, String paymentTerms, int creditDays,
        Boolean active, PersonResponse person) {
}
