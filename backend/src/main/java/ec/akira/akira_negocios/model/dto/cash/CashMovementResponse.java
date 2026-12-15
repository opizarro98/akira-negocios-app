package ec.akira.akira_negocios.model.dto.cash;

import java.math.BigDecimal;
import java.time.LocalDateTime;

import ec.akira.akira_negocios.model.enumEntity.TypeCashMovementEnum;

public record CashMovementResponse(Long cashMovementId, TypeCashMovementEnum type, BigDecimal amount, String reason,
        LocalDateTime date, String createdBy) {
}
