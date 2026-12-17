package ec.akira.akira_negocios.model.dto.debt;

import java.math.BigDecimal;
import java.time.LocalDateTime;

import ec.akira.akira_negocios.model.enumEntity.PaymentMethodEnum;

public record ClientPaymentResponse(Long clientPaymentId, BigDecimal amount, PaymentMethodEnum method,
        String bankAccountLabel, LocalDateTime date, String username, Long cashSessionId, String notes) {
}
