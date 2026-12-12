package ec.akira.akira_negocios.model.dto.person;

import java.time.LocalDate;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/** Datos personales comunes a clientes, empleados y proveedores. */
public record PersonRequest(
        @NotBlank(message = "La identificacion es obligatoria")
        @Size(max = 15, message = "La identificacion no puede superar 15 caracteres") String identification,
        @NotBlank(message = "El nombre es obligatorio") @Size(max = 50, message = "Maximo 50 caracteres") String firstName,
        @Size(max = 50, message = "Maximo 50 caracteres") String middleName,
        @NotBlank(message = "El apellido es obligatorio") @Size(max = 50, message = "Maximo 50 caracteres") String lastName,
        @Size(max = 50, message = "Maximo 50 caracteres") String secondLastName,
        @Pattern(regexp = "\\d{6,10}", message = "Telefono invalido") String landlinePhone,
        @Pattern(regexp = "\\d{10}", message = "El celular debe tener 10 digitos") String mobilePhone,
        @Email(message = "Email invalido") @Size(max = 100, message = "Maximo 100 caracteres") String email,
        @Size(max = 150, message = "Maximo 150 caracteres") String address,
        LocalDate birthDate) {
}
