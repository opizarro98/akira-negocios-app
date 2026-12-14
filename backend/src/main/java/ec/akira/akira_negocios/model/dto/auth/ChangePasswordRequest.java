package ec.akira.akira_negocios.model.dto.auth;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/** El usuario cambia su propia contrasena. */
public record ChangePasswordRequest(
        @NotBlank(message = "La contrasena actual es obligatoria") String currentPassword,
        @NotBlank(message = "La contrasena nueva es obligatoria")
        @Size(min = 8, message = "La contrasena debe tener al menos 8 caracteres") String newPassword) {
}
