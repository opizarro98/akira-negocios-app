package ec.akira.akira_negocios.model.dto.debt;

import java.math.BigDecimal;

import ec.akira.akira_negocios.model.enumEntity.PaymentMethodEnum;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record ClientPaymentRequest(
        @NotNull(message = "El monto es obligatorio")
        @DecimalMin(value = "0.01", message = "El monto debe ser mayor a 0")
        @Digits(integer = 10, fraction = 2, message = "Maximo 2 decimales") BigDecimal amount,
        @NotNull(message = "La forma de pago es obligatoria") PaymentMethodEnum method,
        Long bankAccountId,
        @Size(max = 255, message = "Maximo 255 caracteres") String notes) {
}
