package ec.akira.akira_negocios.model.dto.purchase;

import java.math.BigDecimal;

/** Cuentas por pagar: compras con saldo pendiente y cuantas estan vencidas. */
public record PayableSummary(long count, BigDecimal amount, long overdueCount, BigDecimal overdueAmount) {
}
