package ec.akira.akira_negocios.model.dto.auth;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/** Un administrador asigna una contrasena nueva a otro usuario. */
public record PasswordResetRequest(
        @NotBlank(message = "La contrasena es obligatoria")
        @Size(min = 8, message = "La contrasena debe tener al menos 8 caracteres") String newPassword) {
}
