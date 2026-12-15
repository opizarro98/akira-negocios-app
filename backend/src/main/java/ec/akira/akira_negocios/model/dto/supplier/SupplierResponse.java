package ec.akira.akira_negocios.model.dto.supplier;

import java.util.List;

import ec.akira.akira_negocios.model.dto.person.PersonResponse;

/** missingData: datos que faltan completar en la ficha (vacia si esta completa). */
public record SupplierResponse(Long supplierId, String companyName, String paymentTerms, int creditDays,
        Boolean active, PersonResponse person, List<String> missingData) {
}
