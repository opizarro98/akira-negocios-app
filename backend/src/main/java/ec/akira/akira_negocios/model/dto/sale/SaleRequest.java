package ec.akira.akira_negocios.model.dto.sale;

import java.math.BigDecimal;
import java.util.List;

import ec.akira.akira_negocios.model.enumEntity.PaymentMethodEnum;
import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/**
 * Venta completa. Los precios salen del catalogo, no de la peticion.
 * clientId nulo = consumidor final. Con credit=true, lo que no cubren los pagos queda como
 * deuda del cliente a creditDays dias (30 por defecto). cashReceived es el efectivo que
 * entrega el cliente, para calcular el cambio.
 */
public record SaleRequest(
        @NotNull(message = "La sucursal es obligatoria") Long branchId,
        Long clientId,
        @NotEmpty(message = "Agregue al menos un producto")
        @Size(max = 500, message = "Maximo 500 lineas por venta") List<@Valid @NotNull SaleLineRequest> lines,
        @Size(max = 10, message = "Maximo 10 pagos por venta") List<@Valid @NotNull SalePaymentRequest> payments,
        boolean credit,
        @Min(value = 1, message = "Minimo 1 dia de credito")
        @Max(value = 365, message = "Maximo 365 dias de credito") Integer creditDays,
        @DecimalMin(value = "0.00", message = "El efectivo recibido no puede ser negativo")
        @Digits(integer = 10, fraction = 2, message = "Maximo 2 decimales") BigDecimal cashReceived,
        @Size(max = 500, message = "Maximo 500 caracteres") String remarks) {

    /** discount: descuento de la linea en dolares, sin IVA. */
    public record SaleLineRequest(
            @NotNull(message = "El producto es obligatorio") Long productId,
            @Min(value = 1, message = "La cantidad debe ser mayor a 0")
            @Max(value = 100_000, message = "Cantidad demasiado grande") int quantity,
            @DecimalMin(value = "0.00", message = "El descuento no puede ser negativo")
            @Digits(integer = 10, fraction = 2, message = "Maximo 2 decimales") BigDecimal discount) {
    }

    /** bankAccountId: cuenta de destino (opcional; se ignora en efectivo). */
    public record SalePaymentRequest(
            @NotNull(message = "El metodo de pago es obligatorio")
            PaymentMethodEnum method,
            @NotNull(message = "El monto es obligatorio")
            @DecimalMin(value = "0.01", message = "El monto debe ser mayor a 0")
            @Digits(integer = 10, fraction = 2, message = "Maximo 2 decimales") BigDecimal amount,
            Long bankAccountId) {
    }
}
