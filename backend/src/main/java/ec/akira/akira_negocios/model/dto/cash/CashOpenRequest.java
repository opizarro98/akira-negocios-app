package ec.akira.akira_negocios.model.dto.cash;

import java.math.BigDecimal;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotNull;

public record CashOpenRequest(
        @NotNull(message = "La sucursal es obligatoria") Long branchId,
        @NotNull(message = "El fondo inicial es obligatorio (puede ser 0)")
        @DecimalMin(value = "0", message = "El fondo inicial no puede ser negativo")
        @Digits(integer = 10, fraction = 2, message = "Maximo 2 decimales") BigDecimal openingAmount) {
}
