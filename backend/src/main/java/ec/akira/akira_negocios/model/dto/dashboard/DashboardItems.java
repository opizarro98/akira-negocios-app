package ec.akira.akira_negocios.model.dto.dashboard;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

import ec.akira.akira_negocios.model.enumEntity.StatusSaleEnum;
import ec.akira.akira_negocios.model.enumEntity.TypeInventoryMovementEnum;

/** Piezas que comparten los tableros de inicio. Las ventas anuladas nunca se cuentan. */
public final class DashboardItems {

    private DashboardItems() {
    }

    /** Total vendido y numero de ventas de un periodo. */
    public record SalesTotals(BigDecimal total, long count) {
        public static final SalesTotals EMPTY = new SalesTotals(BigDecimal.ZERO, 0);
    }

    /** Ventas de un dia; credit es la parte vendida a credito (total - credit = cobrado). */
    public record DaySales(LocalDate day, BigDecimal total, BigDecimal credit, long count) {
    }

    /** Monto y conteo agrupados por una etiqueta (forma de pago, vendedor, categoria). */
    public record LabelAmount(String label, BigDecimal amount, long count) {
    }

    public record TopProduct(Long productId, String name, String category, long quantity, BigDecimal total) {
    }

    public record RecentSale(Long saleId, LocalDateTime date, String clientName, String seller, BigDecimal total,
            StatusSaleEnum status) {
    }

    public record OpenCash(Long cashSessionId, String username, String fullName, String branchName,
            LocalDateTime openedAt) {
    }

    /** Deudas pendientes: cuantas, cuanto se debe, y cuantas y cuanto estan vencidas. */
    public record Receivable(long count, BigDecimal amount, long overdueCount, BigDecimal overdueAmount) {
    }

    /** Unidades que entraron y salieron de bodega en un dia. */
    public record DayMovements(LocalDate day, long entries, long exits) {
    }

    public record StockAlert(Long productId, String name, String category, int stock, int minimum) {
    }

    public record ExpiringProduct(Long productId, String name, LocalDate expirationDate, int stock) {
    }

    public record RecentMovement(Long movementId, LocalDateTime date, TypeInventoryMovementEnum type, String product,
            int quantity, String reason, String username) {
    }
}
