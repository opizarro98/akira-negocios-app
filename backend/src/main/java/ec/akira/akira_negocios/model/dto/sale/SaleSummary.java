package ec.akira.akira_negocios.model.dto.sale;

import java.math.BigDecimal;
import java.time.LocalDateTime;

import ec.akira.akira_negocios.model.enumEntity.StatusSaleEnum;

/** Fila del listado de ventas. */
public record SaleSummary(
        Long saleId,
        LocalDateTime date,
        StatusSaleEnum status,
        String clientName,
        String username,
        BigDecimal total) {
}
