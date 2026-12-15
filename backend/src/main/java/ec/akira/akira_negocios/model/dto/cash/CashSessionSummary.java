package ec.akira.akira_negocios.model.dto.cash;

import java.math.BigDecimal;
import java.time.LocalDateTime;

import ec.akira.akira_negocios.model.enumEntity.StatusCashSessionEnum;

/** Fila del historial de cajas. expectedCash, countedCash y difference son null si sigue abierta. */
public record CashSessionSummary(
        Long cashSessionId,
        String branchName,
        String username,
        String userFullName,
        StatusCashSessionEnum status,
        LocalDateTime openedAt,
        LocalDateTime closedAt,
        BigDecimal openingAmount,
        BigDecimal expectedCash,
        BigDecimal countedCash,
        BigDecimal difference) {
}
