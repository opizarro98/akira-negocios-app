package ec.akira.akira_negocios.model.dto.dashboard;

import java.util.List;

import ec.akira.akira_negocios.model.dto.dashboard.DashboardItems.DaySales;
import ec.akira.akira_negocios.model.dto.dashboard.DashboardItems.LabelAmount;
import ec.akira.akira_negocios.model.dto.dashboard.DashboardItems.OpenCash;
import ec.akira.akira_negocios.model.dto.dashboard.DashboardItems.Receivable;
import ec.akira.akira_negocios.model.dto.dashboard.DashboardItems.RecentSale;
import ec.akira.akira_negocios.model.dto.dashboard.DashboardItems.SalesTotals;
import ec.akira.akira_negocios.model.dto.dashboard.DashboardItems.TopProduct;

/**
 * Tablero del administrador. branchId null = todas las sucursales.
 * previousMonth cubre el mes anterior hasta el mismo dia de hoy, para comparar periodos iguales.
 */
public record AdminDashboardResponse(
        Long branchId,
        SalesTotals today,
        SalesTotals yesterday,
        SalesTotals month,
        SalesTotals previousMonth,
        long clients,
        long newClientsThisMonth,
        Receivable receivable,
        long lowStock,
        List<DaySales> last14Days,
        List<DaySales> monthDays,
        List<LabelAmount> paymentMethods,
        List<LabelAmount> sellers,
        List<TopProduct> topProducts,
        List<RecentSale> recentSales,
        List<OpenCash> openCash) {
}
