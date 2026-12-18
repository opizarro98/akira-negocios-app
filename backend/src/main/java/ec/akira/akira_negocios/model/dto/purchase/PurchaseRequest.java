package ec.akira.akira_negocios.model.dto.purchase;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

import ec.akira.akira_negocios.model.enumEntity.PaymentMethodEnum;
import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PastOrPresent;
import jakarta.validation.constraints.Size;

/**
 * Factura de compra. El costo de cada linea es sin IVA y el IVA sale de la tarifa del producto.
 * Al contado (credit=false) se paga el total con payment. A credito queda el saldo por pagar con
 * vencimiento dueDate (por defecto, la fecha de la factura mas los dias de credito del proveedor).
 */
public record PurchaseRequest(
        @NotNull(message = "El proveedor es obligatorio") Long supplierId,
        @NotNull(message = "La sucursal es obligatoria") Long branchId,
        @Size(max = 50, message = "Maximo 50 caracteres") String invoiceNumber,
        @NotNull(message = "La fecha de la factura es obligatoria")
        @PastOrPresent(message = "La fecha de la factura no puede ser futura") LocalDate invoiceDate,
        @NotEmpty(message = "Agregue al menos un producto")
        @Size(max = 500, message = "Maximo 500 lineas por compra") List<@Valid @NotNull PurchaseLineRequest> lines,
        boolean credit,
        LocalDate dueDate,
        @Valid PurchasePaymentRequest payment,
        @Size(max = 500, message = "Maximo 500 caracteres") String remarks) {

    public record PurchaseLineRequest(
            @NotNull(message = "El producto es obligatorio") Long productId,
            @Min(value = 1, message = "La cantidad debe ser mayor a 0")
            @Max(value = 1_000_000, message = "Cantidad demasiado grande") int quantity,
            @NotNull(message = "El costo es obligatorio")
            @DecimalMin(value = "0.00", message = "El costo no puede ser negativo")
            @Digits(integer = 10, fraction = 2, message = "Maximo 2 decimales") BigDecimal unitCost) {
    }

    /**
     * Pago al proveedor. amount solo se usa en los pagos de una compra a credito (al contado se
     * paga el total). fromCash: el efectivo sale de la caja abierta de quien registra.
     */
    public record PurchasePaymentRequest(
            @DecimalMin(value = "0.01", message = "El monto debe ser mayor a 0")
            @Digits(integer = 10, fraction = 2, message = "Maximo 2 decimales") BigDecimal amount,
            @NotNull(message = "La forma de pago es obligatoria") PaymentMethodEnum method,
            Long bankAccountId,
            boolean fromCash,
            @Size(max = 255, message = "Maximo 255 caracteres") String notes) {
    }
}
