package ec.akira.akira_negocios.model.dto.cash;

import java.math.BigDecimal;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record CashCloseRequest(
        @NotNull(message = "Ingrese el efectivo contado")
        @DecimalMin(value = "0", message = "El efectivo contado no puede ser negativo")
        @Digits(integer = 10, fraction = 2, message = "Maximo 2 decimales") BigDecimal countedCash,
        @Size(max = 255, message = "Maximo 255 caracteres") String notes) {
}
