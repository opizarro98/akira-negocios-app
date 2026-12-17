package ec.akira.akira_negocios.model.dto.cash;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

import ec.akira.akira_negocios.model.enumEntity.StatusCashSessionEnum;

/**
 * Turno de caja con su resumen. Con la caja abierta, expectedCash se calcula al momento;
 * cerrada, es el valor guardado al cierre.
 *
 * <p>expectedCash = openingAmount + cashSales + debtPaymentsCash + cashIncome - cashWithdrawals.
 * creditSales es la parte de las ventas que quedo a credito (no entra a la caja).
 * debtPaymentsCash y debtPaymentsOther son los abonos de clientes cobrados en el turno.
 * Las ventas anuladas con la caja abierta no cuentan (voidedCount dice cuantas hubo).
 */
public record CashSessionResponse(
        Long cashSessionId,
        Long branchId,
        String branchName,
        String username,
        String userFullName,
        StatusCashSessionEnum status,
        LocalDateTime openedAt,
        BigDecimal openingAmount,
        LocalDateTime closedAt,
        String closedBy,
        long salesCount,
        BigDecimal salesTotal,
        BigDecimal cashSales,
        BigDecimal cardSales,
        BigDecimal transferSales,
        BigDecimal qrSales,
        BigDecimal creditSales,
        long voidedCount,
        BigDecimal debtPaymentsCash,
        BigDecimal debtPaymentsOther,
        BigDecimal cashIncome,
        BigDecimal cashWithdrawals,
        BigDecimal expectedCash,
        BigDecimal countedCash,
        BigDecimal difference,
        String closingNotes,
        List<CashMovementResponse> movements) {
}
