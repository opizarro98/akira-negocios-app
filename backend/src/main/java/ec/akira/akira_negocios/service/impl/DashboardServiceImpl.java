package ec.akira.akira_negocios.service.impl;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import ec.akira.akira_negocios.error.BusinessException;
import ec.akira.akira_negocios.error.ResourceNotFoundException;
import ec.akira.akira_negocios.model.dto.dashboard.AdminDashboardResponse;
import ec.akira.akira_negocios.model.dto.dashboard.DashboardItems.DayMovements;
import ec.akira.akira_negocios.model.dto.dashboard.DashboardItems.DaySales;
import ec.akira.akira_negocios.model.dto.dashboard.SellerDashboardResponse;
import ec.akira.akira_negocios.model.dto.dashboard.WarehouseDashboardResponse;
import ec.akira.akira_negocios.model.entity.Branch;
import ec.akira.akira_negocios.model.entity.User;
import ec.akira.akira_negocios.repository.BranchRepo;
import ec.akira.akira_negocios.repository.CompanyRepo;
import ec.akira.akira_negocios.repository.DashboardQueries;
import ec.akira.akira_negocios.repository.EmployeeRepo;
import ec.akira.akira_negocios.repository.UserRepo;
import ec.akira.akira_negocios.service.BranchService;
import ec.akira.akira_negocios.service.DashboardService;
import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class DashboardServiceImpl implements DashboardService {

    private static final int EXPIRING_DAYS = 30;

    private final DashboardQueries queries;
    private final UserRepo userRepo;
    private final EmployeeRepo employeeRepo;
    private final BranchRepo branchRepo;
    private final BranchService branchService;
    private final CompanyRepo companyRepo;

    @Override
    public AdminDashboardResponse admin(Long branchId) {
        if (branchId != null) {
            branchService.requireActive(branchId);
        }
        Periods p = Periods.now();
        // Una sola consulta cubre los ultimos 14 dias y el mes en curso.
        LocalDate chartFrom = p.today.minusDays(13).isBefore(p.monthStart) ? p.today.minusDays(13) : p.monthStart;
        List<DaySales> days = fillDays(queries.salesByDay(branchId, null, chartFrom.atStartOfDay(), p.tomorrow()),
                chartFrom, p.today);

        return new AdminDashboardResponse(branchId,
                queries.salesTotals(branchId, null, p.todayStart(), p.tomorrow()),
                queries.salesTotals(branchId, null, p.yesterdayStart(), p.todayStart()),
                queries.salesTotals(branchId, null, p.monthFrom(), p.tomorrow()),
                queries.salesTotals(branchId, null, p.previousMonthStart(), p.previousMonthEnd()),
                queries.activeClients(),
                queries.clientsCreatedSince(p.monthFrom()),
                queries.receivable(branchId, null, p.today),
                queries.lowStockCount(branchId),
                days.stream().filter(d -> !d.day().isBefore(p.today.minusDays(13))).toList(),
                days.stream().filter(d -> !d.day().isBefore(p.monthStart)).toList(),
                queries.paymentMethods(branchId, null, p.monthFrom(), p.tomorrow()),
                queries.salesBySeller(branchId, p.monthFrom(), p.tomorrow(), 6),
                queries.topProducts(branchId, null, p.monthFrom(), p.tomorrow(), 6),
                queries.recentSales(branchId, null, 7),
                queries.openCashSessions(branchId));
    }

    @Override
    public SellerDashboardResponse seller(String username) {
        Long userId = user(username).getUserId();
        Periods p = Periods.now();
        LocalDate from = p.today.minusDays(6);
        return new SellerDashboardResponse(
                queries.salesTotals(null, userId, p.todayStart(), p.tomorrow()),
                queries.salesTotals(null, userId, p.yesterdayStart(), p.todayStart()),
                queries.salesTotals(null, userId, p.monthFrom(), p.tomorrow()),
                queries.salesTotals(null, userId, p.previousMonthStart(), p.previousMonthEnd()),
                queries.receivable(null, userId, p.today),
                fillDays(queries.salesByDay(null, userId, from.atStartOfDay(), p.tomorrow()), from, p.today),
                queries.paymentMethods(null, userId, p.todayStart(), p.tomorrow()),
                queries.topProducts(null, userId, p.monthFrom(), p.tomorrow(), 5),
                queries.recentSales(null, userId, 6));
    }

    @Override
    public WarehouseDashboardResponse warehouse(Long branchId, String username) {
        Branch branch = branchId != null ? branchService.requireActive(branchId) : defaultBranch(user(username));
        Long id = branch.getBranchId();
        Periods p = Periods.now();
        LocalDate from = p.today.minusDays(13);
        LocalDate until = p.today.plusDays(EXPIRING_DAYS);
        List<DayMovements> days = fillMovements(queries.movementsByDay(id, from.atStartOfDay(), p.tomorrow()), from,
                p.today);
        DayMovements today = days.get(days.size() - 1);
        // Sin empresa configurada se asume el valor por defecto (controlar vencimientos).
        boolean trackExpiration = companyRepo.findFirstByOrderByCompanyIdAsc().map(c -> c.isTrackExpiration())
                .orElse(true);

        return new WarehouseDashboardResponse(id, branch.getName(), trackExpiration,
                queries.activeProducts(),
                queries.lowStockCount(id),
                queries.outOfStockCount(id),
                trackExpiration ? queries.expiringCount(id, until) : 0,
                queries.totalUnits(id),
                queries.incompleteSuppliers(),
                queries.movementsCount(id, p.todayStart(), p.tomorrow()),
                today.entries(),
                today.exits(),
                days,
                queries.stockByCategory(id),
                queries.lowStockItems(id, 8),
                trackExpiration ? queries.expiring(id, until, 6) : Collections.emptyList(),
                queries.recentMovements(id, 8));
    }

    private User user(String username) {
        return userRepo.findByUsername(username)
                .orElseThrow(() -> new ResourceNotFoundException("Usuario no encontrado"));
    }

    /** La sucursal del empleado si esta activa; si no, la primera sucursal activa. */
    private Branch defaultBranch(User user) {
        return employeeRepo.findFirstByPersonPersonId(user.getPerson().getPersonId())
                .map(e -> e.getBranch())
                .filter(b -> b != null && Boolean.TRUE.equals(b.getActive()))
                .or(() -> branchRepo.findByActiveTrueOrderByNameAsc().stream().findFirst())
                .orElseThrow(() -> new BusinessException("No hay sucursales activas"));
    }

    /** Un punto por dia de from a to, en cero los dias sin ventas, para que el grafico no salte dias. */
    static List<DaySales> fillDays(List<DaySales> rows, LocalDate from, LocalDate to) {
        Map<LocalDate, DaySales> byDay = rows.stream().collect(Collectors.toMap(DaySales::day, Function.identity()));
        List<DaySales> result = new ArrayList<>();
        for (LocalDate d = from; !d.isAfter(to); d = d.plusDays(1)) {
            result.add(byDay.getOrDefault(d, new DaySales(d, BigDecimal.ZERO, BigDecimal.ZERO, 0)));
        }
        return result;
    }

    static List<DayMovements> fillMovements(List<DayMovements> rows, LocalDate from, LocalDate to) {
        Map<LocalDate, DayMovements> byDay = rows.stream()
                .collect(Collectors.toMap(DayMovements::day, Function.identity()));
        List<DayMovements> result = new ArrayList<>();
        for (LocalDate d = from; !d.isAfter(to); d = d.plusDays(1)) {
            result.add(byDay.getOrDefault(d, new DayMovements(d, 0, 0)));
        }
        return result;
    }

    /** Limites de los periodos que comparan los tableros; los rangos son [desde, hasta). */
    private record Periods(LocalDate today, LocalDate monthStart) {

        static Periods now() {
            LocalDate today = LocalDate.now();
            return new Periods(today, today.withDayOfMonth(1));
        }

        LocalDateTime todayStart() {
            return today.atStartOfDay();
        }

        LocalDateTime tomorrow() {
            return today.plusDays(1).atStartOfDay();
        }

        LocalDateTime yesterdayStart() {
            return today.minusDays(1).atStartOfDay();
        }

        LocalDateTime monthFrom() {
            return monthStart.atStartOfDay();
        }

        LocalDateTime previousMonthStart() {
            return monthStart.minusMonths(1).atStartOfDay();
        }

        /** Mes anterior hasta el mismo dia de hoy (o su ultimo dia si es mas corto), inclusive. */
        LocalDateTime previousMonthEnd() {
            LocalDate prev = monthStart.minusMonths(1);
            int day = Math.min(today.getDayOfMonth(), prev.lengthOfMonth());
            return prev.withDayOfMonth(day).plusDays(1).atStartOfDay();
        }
    }
}
