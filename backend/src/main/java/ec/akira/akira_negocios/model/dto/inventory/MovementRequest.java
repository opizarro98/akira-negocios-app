package ec.akira.akira_negocios.model.dto.inventory;

import ec.akira.akira_negocios.model.enumEntity.TypeInventoryMovementEnum;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record MovementRequest(
        @NotNull(message = "La sucursal es obligatoria") Long branchId,
        @NotNull(message = "El producto es obligatorio") Long productId,
        @NotNull(message = "El tipo de movimiento es obligatorio") TypeInventoryMovementEnum type,
        @Min(value = 1, message = "La cantidad debe ser mayor a 0")
        @Max(value = 1_000_000, message = "Cantidad demasiado grande") int quantity,
        @NotBlank(message = "El motivo es obligatorio")
        @Size(max = 255, message = "Maximo 255 caracteres") String reason) {
}
