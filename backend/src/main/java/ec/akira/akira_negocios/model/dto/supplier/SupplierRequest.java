package ec.akira.akira_negocios.model.dto.supplier;

import ec.akira.akira_negocios.model.dto.person.PersonRequest;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/** person = persona de contacto del proveedor (su identificacion suele ser el RUC). */
public record SupplierRequest(
        @NotNull(message = "Los datos del contacto son obligatorios") @Valid PersonRequest person,
        @NotBlank(message = "El nombre de la empresa es obligatorio")
        @Size(max = 150, message = "Maximo 150 caracteres") String companyName,
        @Size(max = 150, message = "Maximo 150 caracteres") String paymentTerms,
        @Min(value = 0, message = "Los dias de credito no pueden ser negativos") int creditDays) {
}
