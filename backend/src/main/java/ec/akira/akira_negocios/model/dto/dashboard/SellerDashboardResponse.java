package ec.akira.akira_negocios.model.dto.dashboard;

import java.util.List;

import ec.akira.akira_negocios.model.dto.dashboard.DashboardItems.DaySales;
import ec.akira.akira_negocios.model.dto.dashboard.DashboardItems.LabelAmount;
import ec.akira.akira_negocios.model.dto.dashboard.DashboardItems.Receivable;
import ec.akira.akira_negocios.model.dto.dashboard.DashboardItems.RecentSale;
import ec.akira.akira_negocios.model.dto.dashboard.DashboardItems.SalesTotals;
import ec.akira.akira_negocios.model.dto.dashboard.DashboardItems.TopProduct;

/** Tablero del vendedor: solo sus propias ventas. receivable son las deudas de sus ventas a credito. */
public record SellerDashboardResponse(
        SalesTotals today,
        SalesTotals yesterday,
        SalesTotals month,
        SalesTotals previousMonth,
        Receivable receivable,
        List<DaySales> last7Days,
        List<LabelAmount> todayPayments,
        List<TopProduct> topProducts,
        List<RecentSale> recentSales) {
}
