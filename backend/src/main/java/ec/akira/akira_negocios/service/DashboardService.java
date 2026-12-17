package ec.akira.akira_negocios.service;

import ec.akira.akira_negocios.model.dto.dashboard.AdminDashboardResponse;
import ec.akira.akira_negocios.model.dto.dashboard.SellerDashboardResponse;
import ec.akira.akira_negocios.model.dto.dashboard.WarehouseDashboardResponse;

/** Tableros de la pantalla de inicio, uno por rol. */
public interface DashboardService {

    /** branchId null = todas las sucursales. */
    AdminDashboardResponse admin(Long branchId);

    /** Solo las ventas del usuario. */
    SellerDashboardResponse seller(String username);

    /** branchId null = la sucursal del empleado, o la primera sucursal activa si no tiene. */
    WarehouseDashboardResponse warehouse(Long branchId, String username);
}
