package ec.akira.akira_negocios.controller;

import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import ec.akira.akira_negocios.model.dto.dashboard.AdminDashboardResponse;
import ec.akira.akira_negocios.model.dto.dashboard.SellerDashboardResponse;
import ec.akira.akira_negocios.model.dto.dashboard.WarehouseDashboardResponse;
import ec.akira.akira_negocios.service.DashboardService;
import lombok.RequiredArgsConstructor;

/** Tableros de inicio por rol. */
@RestController
@RequestMapping("/dashboard")
@RequiredArgsConstructor
public class DashboardController {

    private final DashboardService dashboardService;

    @GetMapping("/admin")
    @PreAuthorize("hasRole('ADMINISTRADOR')")
    public AdminDashboardResponse admin(@RequestParam(required = false) Long branchId) {
        return dashboardService.admin(branchId);
    }

    @GetMapping("/seller")
    @PreAuthorize("hasAnyRole('ADMINISTRADOR', 'VENDEDOR')")
    public SellerDashboardResponse seller(Authentication auth) {
        return dashboardService.seller(auth.getName());
    }

    @GetMapping("/warehouse")
    @PreAuthorize("hasAnyRole('ADMINISTRADOR', 'BODEGUERO')")
    public WarehouseDashboardResponse warehouse(@RequestParam(required = false) Long branchId, Authentication auth) {
        return dashboardService.warehouse(branchId, auth.getName());
    }
}
