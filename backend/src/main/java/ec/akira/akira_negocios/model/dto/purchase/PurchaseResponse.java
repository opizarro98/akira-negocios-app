package ec.akira.akira_negocios.model.dto.purchase;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

import ec.akira.akira_negocios.model.enumEntity.PaymentMethodEnum;
import ec.akira.akira_negocios.model.enumEntity.StatusPurchaseEnum;

/** Compra. lines y payments solo vienen en el detalle; en el listado son null. */
public record PurchaseResponse(
        Long purchaseId,
        Long supplierId,
        String supplierName,
        String supplierIdentification,
        Long branchId,
        String branchName,
        String username,
        LocalDateTime registeredAt,
        String invoiceNumber,
        LocalDate invoiceDate,
        int itemCount,
        BigDecimal subtotal,
        BigDecimal taxTotal,
        BigDecimal total,
        BigDecimal paidAmount,
        BigDecimal pendingAmount,
        StatusPurchaseEnum status,
        LocalDate dueDate,
        boolean overdue,
        String remarks,
        List<Line> lines,
        List<Payment> payments) {

    /** retailPrice y margin (en %, sobre el precio de venta sin IVA) son los actuales del producto. */
    public record Line(Long productId, String productName, String barcode, int quantity, BigDecimal unitCost,
            BigDecimal previousCost, BigDecimal taxRate, BigDecimal subtotal, BigDecimal taxAmount,
            BigDecimal total, BigDecimal retailPrice, BigDecimal margin) {
    }

    public record Payment(Long supplierPaymentId, BigDecimal amount, PaymentMethodEnum method,
            String bankAccountLabel, LocalDateTime date, String username, Long cashSessionId, String notes) {
    }
}
