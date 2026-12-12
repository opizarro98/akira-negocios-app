package ec.akira.akira_negocios.model.dto.client;

import java.math.BigDecimal;

import ec.akira.akira_negocios.model.dto.person.PersonRequest;
import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;

public record ClientRequest(
        @NotNull(message = "Los datos personales son obligatorios") @Valid PersonRequest person,
        @DecimalMin(value = "0.00", message = "El limite de credito no puede ser negativo") BigDecimal creditLimit) {
}
