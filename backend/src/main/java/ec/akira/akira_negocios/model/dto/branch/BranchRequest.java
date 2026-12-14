package ec.akira.akira_negocios.model.dto.branch;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record BranchRequest(
        @NotBlank(message = "El nombre es obligatorio") @Size(max = 150, message = "Maximo 150 caracteres") String name,
        @NotBlank(message = "La direccion es obligatoria") @Size(max = 150, message = "Maximo 150 caracteres") String address,
        @Pattern(regexp = "\\d{6,10}", message = "Telefono invalido") String conventionalPhone,
        @Pattern(regexp = "\\d{10}", message = "El celular debe tener 10 digitos") String mobilePhone) {
}
