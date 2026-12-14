package ec.akira.akira_negocios.model.dto.inventory;

import java.time.LocalDateTime;

import ec.akira.akira_negocios.model.enumEntity.TypeInventoryMovementEnum;

public record MovementResponse(
        Long movementId,
        LocalDateTime date,
        TypeInventoryMovementEnum type,
        int quantity,
        int stockAfter,
        String reason,
        Long productId,
        String productName,
        Long branchId,
        String branchName,
        String username) {
}
