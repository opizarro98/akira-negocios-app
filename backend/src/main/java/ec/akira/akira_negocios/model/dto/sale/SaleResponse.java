package ec.akira.akira_negocios.model.dto.sale;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

import ec.akira.akira_negocios.model.enumEntity.PaymentMethodEnum;
import ec.akira.akira_negocios.model.enumEntity.StatusSaleEnum;

/**
 * Venta con su detalle, lista para mostrar o imprimir el ticket.
 * subtotalTaxed / subtotalZero: base gravada con IVA y base 0% (sin IVA, con descuentos).
 * creditAmount y dueDate solo vienen en ventas a credito.
 */
public record SaleResponse(
        Long saleId,
        LocalDateTime date,
        StatusSaleEnum status,
        Long branchId,
        String branchName,
        Long clientId,
        String clientIdentification,
        String clientName,
        String username,
        String sellerName,
        BigDecimal subtotalTaxed,
        BigDecimal subtotalZero,
        BigDecimal subtotal,
        BigDecimal discountTotal,
        BigDecimal taxTotal,
        BigDecimal total,
        BigDecimal cashReceived,
        BigDecimal change,
        BigDecimal creditAmount,
        BigDecimal creditPending,
        LocalDate dueDate,
        String remarks,
        LocalDateTime voidedAt,
        String voidedBy,
        String voidReason,
        List<Line> lines,
        List<Payment> payments) {

    public record Line(
            Long productId,
            String productName,
            String barcode,
            int quantity,
            BigDecimal unitPrice,
            BigDecimal unitPriceWithTax,
            BigDecimal discount,
            BigDecimal subtotal,
            BigDecimal taxRate,
            BigDecimal taxAmount,
            BigDecimal total) {
    }

    public record Payment(PaymentMethodEnum method, BigDecimal amount, Long bankAccountId, String bankAccountLabel) {
    }
}
