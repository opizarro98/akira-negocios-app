package ec.akira.akira_negocios.model.dto.auth;

import java.util.List;

import ec.akira.akira_negocios.model.enumEntity.RolUserEnum;
import lombok.Builder;

/**
 * Respuesta del login. branchId y branchName son nulos cuando el usuario no
 * esta asignado a una sucursal (por ejemplo, el administrador inicial).
 */
@Builder
public record AuthResponse(
        String token,
        long expiresInMs,
        String username,
        String fullName,
        List<RolUserEnum> roles,
        Long branchId,
        String branchName) {
}
