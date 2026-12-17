package ec.akira.akira_negocios.model.dto.bank;

import ec.akira.akira_negocios.model.enumEntity.BankAccountEnum;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record BankAccountRequest(
        @NotNull(message = "El banco es obligatorio") Long bankId,
        @NotNull(message = "El tipo de cuenta es obligatorio") BankAccountEnum type,
        @NotBlank(message = "El numero de cuenta es obligatorio")
        @Pattern(regexp = "[0-9-]{4,25}", message = "Solo numeros y guiones (4 a 25 caracteres)") String accountNumber,
        @Size(max = 100, message = "Maximo 100 caracteres") String holderName) {
}
