package ec.akira.akira_negocios.model.dto.cash;

import java.math.BigDecimal;

import ec.akira.akira_negocios.model.enumEntity.TypeCashMovementEnum;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record CashMovementRequest(
        @NotNull(message = "Indique si es ingreso o retiro") TypeCashMovementEnum type,
        @NotNull(message = "El monto es obligatorio")
        @DecimalMin(value = "0.01", message = "El monto debe ser mayor a 0")
        @Digits(integer = 10, fraction = 2, message = "Maximo 2 decimales") BigDecimal amount,
        @NotBlank(message = "El motivo es obligatorio") @Size(max = 255, message = "Maximo 255 caracteres") String reason) {
}
