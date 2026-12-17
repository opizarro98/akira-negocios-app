package ec.akira.akira_negocios.model.dto.dashboard;

import java.util.List;

import ec.akira.akira_negocios.model.dto.dashboard.DashboardItems.DayMovements;
import ec.akira.akira_negocios.model.dto.dashboard.DashboardItems.ExpiringProduct;
import ec.akira.akira_negocios.model.dto.dashboard.DashboardItems.LabelAmount;
import ec.akira.akira_negocios.model.dto.dashboard.DashboardItems.RecentMovement;
import ec.akira.akira_negocios.model.dto.dashboard.DashboardItems.StockAlert;

/**
 * Tablero de bodega de una sucursal. stockByCategory: amount = unidades en stock, count = productos.
 * expiringSoon cuenta productos con stock que vencen en los proximos 30 dias (o ya vencidos);
 * con trackExpiration en false (la tienda no controla vencimientos) va en 0 y expiring vacio.
 */
public record WarehouseDashboardResponse(
        Long branchId,
        String branchName,
        boolean trackExpiration,
        long activeProducts,
        long lowStock,
        long outOfStock,
        long expiringSoon,
        long totalUnits,
        long incompleteSuppliers,
        long movementsToday,
        long unitsInToday,
        long unitsOutToday,
        List<DayMovements> last14Days,
        List<LabelAmount> stockByCategory,
        List<StockAlert> lowStockItems,
        List<ExpiringProduct> expiring,
        List<RecentMovement> recentMovements) {
}
