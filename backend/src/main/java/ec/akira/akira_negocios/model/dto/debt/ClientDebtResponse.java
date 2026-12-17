package ec.akira.akira_negocios.model.dto.debt;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

import ec.akira.akira_negocios.model.enumEntity.StatusClientDebEnum;

/**
 * Deuda de un cliente. paidAmount = originalAmount - pendingAmount (salvo si esta anulada).
 * payments solo viene en el detalle; en el listado es null.
 */
public record ClientDebtResponse(
        Long clientDebtId,
        Long clientId,
        String clientIdentification,
        String clientName,
        Long saleId,
        LocalDateTime saleDate,
        Long branchId,
        String branchName,
        BigDecimal originalAmount,
        BigDecimal paidAmount,
        BigDecimal pendingAmount,
        LocalDate dueDate,
        boolean overdue,
        StatusClientDebEnum status,
        List<ClientPaymentResponse> payments) {
}
