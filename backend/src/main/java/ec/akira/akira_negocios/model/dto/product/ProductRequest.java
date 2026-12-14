package ec.akira.akira_negocios.model.dto.product;

import java.math.BigDecimal;
import java.time.LocalDate;

import ec.akira.akira_negocios.model.enumEntity.TypeProductEnum;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/** Precios sin IVA; el IVA se calcula con taxRate. */
public record ProductRequest(
        @NotBlank(message = "El nombre es obligatorio") @Size(max = 150, message = "Maximo 150 caracteres") String name,
        @Size(max = 500, message = "Maximo 500 caracteres") String description,
        @DecimalMin(value = "0.00", message = "El precio de compra no puede ser negativo")
        @Digits(integer = 10, fraction = 2, message = "Maximo 2 decimales") BigDecimal purchasePrice,
        @NotNull(message = "El precio de venta es obligatorio")
        @DecimalMin(value = "0.01", message = "El precio de venta debe ser mayor a 0")
        @Digits(integer = 10, fraction = 2, message = "Maximo 2 decimales") BigDecimal retailPrice,
        @DecimalMin(value = "0.00", message = "El precio mayorista no puede ser negativo")
        @Digits(integer = 10, fraction = 2, message = "Maximo 2 decimales") BigDecimal wholesalePrice,
        @NotNull(message = "La tarifa de IVA es obligatoria")
        @DecimalMin(value = "0.00", message = "La tarifa no puede ser negativa")
        @DecimalMax(value = "100.00", message = "La tarifa no puede superar 100") BigDecimal taxRate,
        LocalDate expirationDate,
        @Size(max = 255, message = "Maximo 255 caracteres") String image,
        @Size(max = 100, message = "Maximo 100 caracteres") String barcode,
        TypeProductEnum type,
        @NotNull(message = "El stock minimo es obligatorio")
        @Min(value = 0, message = "El stock minimo no puede ser negativo") Integer minimumStock,
        @NotNull(message = "La categoria es obligatoria") Long categoryId,
        Long supplierId) {
}
