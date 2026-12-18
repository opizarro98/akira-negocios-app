package ec.akira.akira_negocios.service.impl;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import org.springframework.data.domain.Sort;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import ec.akira.akira_negocios.error.BusinessException;
import ec.akira.akira_negocios.error.ResourceNotFoundException;
import ec.akira.akira_negocios.model.dto.cash.CashCloseRequest;
import ec.akira.akira_negocios.model.dto.cash.CashMovementRequest;
import ec.akira.akira_negocios.model.dto.cash.CashMovementResponse;
import ec.akira.akira_negocios.model.dto.cash.CashOpenRequest;
import ec.akira.akira_negocios.model.dto.cash.CashSessionResponse;
import ec.akira.akira_negocios.model.dto.cash.CashSessionSummary;
import ec.akira.akira_negocios.model.dto.common.PageResponse;
import ec.akira.akira_negocios.model.dto.common.Pages;
import ec.akira.akira_negocios.model.entity.Branch;
import ec.akira.akira_negocios.model.entity.CashMovement;
import ec.akira.akira_negocios.model.entity.CashSession;
import ec.akira.akira_negocios.model.entity.Person;
import ec.akira.akira_negocios.model.entity.User;
import ec.akira.akira_negocios.model.enumEntity.PaymentMethodEnum;
import ec.akira.akira_negocios.model.enumEntity.StatusCashSessionEnum;
import ec.akira.akira_negocios.model.enumEntity.TypeCashMovementEnum;
import ec.akira.akira_negocios.repository.CashMovementRepo;
import ec.akira.akira_negocios.repository.CashSessionRepo;
import ec.akira.akira_negocios.repository.ClientPaymentRepo;
import ec.akira.akira_negocios.repository.UserRepo;
import ec.akira.akira_negocios.service.BranchService;
import ec.akira.akira_negocios.service.CashSessionService;
import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class CashSessionServiceImpl implements CashSessionService {

    private final CashSessionRepo cashSessionRepo;
    private final CashMovementRepo cashMovementRepo;
    private final ClientPaymentRepo clientPaymentRepo;
    private final UserRepo userRepo;
    private final BranchService branchService;
    private final SellerBranchPolicy branchPolicy;

    @Override
    @Transactional(readOnly = true)
    public Optional<CashSessionResponse> current(String username) {
        User user = user(username);
        return cashSessionRepo.findFirstByUserUserIdAndStatus(user.getUserId(), StatusCashSessionEnum.ABIERTA)
                .map(this::toResponse);
    }

    @Override
    @Transactional
    public CashSessionResponse open(CashOpenRequest request, String username) {
        User user = user(username);
        cashSessionRepo.findFirstByUserUserIdAndStatus(user.getUserId(), StatusCashSessionEnum.ABIERTA)
                .ifPresent(open -> {
                    throw new BusinessException("Ya tiene una caja abierta en " + open.getBranch().getName()
                            + " desde " + open.getOpenedAt().toLocalDate() + ". Cierrela antes de abrir otra");
                });
        Branch branch = branchService.requireActive(request.branchId());
        branchPolicy.check(user, branch, "abrir caja");

        CashSession session = new CashSession();
        session.setBranch(branch);
        session.setUser(user);
        session.setStatus(StatusCashSessionEnum.ABIERTA);
        session.setOpenedAt(LocalDateTime.now());
        session.setOpeningAmount(money(request.openingAmount()));
        // saveAndFlush: si otra peticion abrio una caja al mismo tiempo, el indice unico
        // ux_cash_session_open_user lo rechaza aqui y no al final de la transaccion.
        return toResponse(cashSessionRepo.saveAndFlush(session));
    }

    @Override
    @Transactional
    public CashSessionResponse addMovement(Long cashSessionId, CashMovementRequest request, String username) {
        User user = user(username);
        CashSession session = lockOpen(cashSessionId, user);
        BigDecimal amount = money(request.amount());
        if (request.type() == TypeCashMovementEnum.RETIRO) {
            BigDecimal available = totals(session).expectedCash();
            if (amount.compareTo(available) > 0) {
                throw new BusinessException("No hay suficiente efectivo en caja: disponible $" + available);
            }
        }
        CashMovement movement = new CashMovement();
        movement.setCashSession(session);
        movement.setType(request.type());
        movement.setAmount(amount);
        movement.setReason(request.reason().trim());
        movement.setDate(LocalDateTime.now());
        cashMovementRepo.save(movement);
        return toResponse(session);
    }

    @Override
    @Transactional
    public CashSessionResponse close(Long cashSessionId, CashCloseRequest request, String username) {
        User user = user(username);
        CashSession session = lockOpen(cashSessionId, user);
        BigDecimal expected = totals(session).expectedCash();
        BigDecimal counted = money(request.countedCash());
        session.setStatus(StatusCashSessionEnum.CERRADA);
        session.setClosedAt(LocalDateTime.now());
        session.setClosedBy(user.getUsername());
        session.setExpectedCash(expected);
        session.setCountedCash(counted);
        session.setDifference(counted.subtract(expected));
        session.setClosingNotes(StringUtils.hasText(request.notes()) ? request.notes().trim() : null);
        return toResponse(cashSessionRepo.save(session));
    }

    @Override
    @Transactional(readOnly = true)
    public CashSessionResponse findById(Long cashSessionId, String username) {
        User user = user(username);
        CashSession session = cashSessionRepo.findWithRelationsByCashSessionId(cashSessionId)
                .orElseThrow(() -> new ResourceNotFoundException("Caja", cashSessionId));
        checkOwnerOrAdmin(session, user);
        return toResponse(session);
    }

    @Override
    @Transactional(readOnly = true)
    public PageResponse<CashSessionSummary> search(Long branchId, LocalDate from, LocalDate to, int page, int size,
            String username) {
        User user = user(username);
        LocalDate start = from != null ? from : LocalDate.now();
        LocalDate end = to != null ? to : start;
        if (end.isBefore(start)) {
            throw new BusinessException("La fecha final es anterior a la inicial");
        }
        Long userId = SellerBranchPolicy.isAdmin(user) ? null : user.getUserId();
        return PageResponse.of(cashSessionRepo.search(branchId, userId, start.atStartOfDay(),
                end.plusDays(1).atStartOfDay(), Pages.of(page, size, Sort.unsorted())), this::toSummary);
    }

    @Override
    @Transactional
    public CashSession requireOpenForSale(User user, Branch branch) {
        CashSession session = cashSessionRepo.lockByUserAndStatus(user.getUserId(), StatusCashSessionEnum.ABIERTA)
                .orElseThrow(() -> new BusinessException("Abra su caja antes de vender"));
        if (!session.getBranch().getBranchId().equals(branch.getBranchId())) {
            throw new BusinessException("Su caja esta abierta en " + session.getBranch().getName()
                    + ". Venda en esa sucursal o cierre la caja y abra una en " + branch.getName());
        }
        return session;
    }

    @Override
    @Transactional
    public CashSession requireOpen(User user, String action) {
        return cashSessionRepo.lockByUserAndStatus(user.getUserId(), StatusCashSessionEnum.ABIERTA)
                .orElseThrow(() -> new BusinessException("Abra su caja antes de " + action));
    }

    @Override
    @Transactional
    public CashSession lock(Long cashSessionId) {
        return cashSessionRepo.lockById(cashSessionId)
                .orElseThrow(() -> new ResourceNotFoundException("Caja", cashSessionId));
    }

    @Override
    @Transactional
    public void refundCash(User user, BigDecimal amount, String reason) {
        withdrawCash(user, amount, reason, "devolver");
    }

    @Override
    @Transactional
    public CashSession withdrawCash(User user, BigDecimal amount, String reason, String verb) {
        CashSession session = cashSessionRepo.lockByUserAndStatus(user.getUserId(), StatusCashSessionEnum.ABIERTA)
                .orElseThrow(() -> new BusinessException("Abra su caja para " + verb + " $" + money(amount)
                        + " en efectivo"));
        BigDecimal available = totals(session).expectedCash();
        if (money(amount).compareTo(available) > 0) {
            throw new BusinessException("No hay suficiente efectivo en su caja para " + verb + " $" + money(amount)
                    + ": disponible $" + available);
        }
        CashMovement movement = new CashMovement();
        movement.setCashSession(session);
        movement.setType(TypeCashMovementEnum.RETIRO);
        movement.setAmount(money(amount));
        movement.setReason(reason);
        movement.setDate(LocalDateTime.now());
        cashMovementRepo.save(movement);
        return session;
    }

    // ---- apoyo ----

    private User user(String username) {
        return userRepo.findByUsername(username)
                .orElseThrow(() -> new ResourceNotFoundException("Usuario no encontrado"));
    }

    /** Caja abierta bloqueada. Solo su duenio registra movimientos y la cierra; un administrador tambien. */
    private CashSession lockOpen(Long cashSessionId, User user) {
        CashSession session = cashSessionRepo.lockById(cashSessionId)
                .orElseThrow(() -> new ResourceNotFoundException("Caja", cashSessionId));
        checkOwnerOrAdmin(session, user);
        if (session.getStatus() != StatusCashSessionEnum.ABIERTA) {
            throw new BusinessException("La caja ya esta cerrada");
        }
        return session;
    }

    private static void checkOwnerOrAdmin(CashSession session, User user) {
        if (!session.getUser().getUserId().equals(user.getUserId()) && !SellerBranchPolicy.isAdmin(user)) {
            throw new AccessDeniedException("La caja es de otro usuario");
        }
    }

    private static BigDecimal money(BigDecimal value) {
        return value.setScale(2, RoundingMode.HALF_UP);
    }

    private static BigDecimal zero() {
        return BigDecimal.ZERO.setScale(2);
    }

    /** Sumas del turno calculadas desde las ventas y los movimientos. */
    private record Totals(long salesCount, BigDecimal salesTotal, Map<PaymentMethodEnum, BigDecimal> payments,
            BigDecimal paid, long voidedCount, BigDecimal debtCash, BigDecimal debtOther, BigDecimal income,
            BigDecimal withdrawals, BigDecimal expectedCash, List<CashMovement> movements) {

        BigDecimal byMethod(PaymentMethodEnum method) {
            return payments.getOrDefault(method, zero());
        }
    }

    private Totals totals(CashSession session) {
        Long id = session.getCashSessionId();
        Map<PaymentMethodEnum, BigDecimal> payments = new EnumMap<>(PaymentMethodEnum.class);
        BigDecimal paid = zero();
        for (Object[] row : cashSessionRepo.paymentsByMethod(id)) {
            BigDecimal amount = money((BigDecimal) row[1]);
            payments.put((PaymentMethodEnum) row[0], amount);
            paid = paid.add(amount);
        }
        Object[] sales = cashSessionRepo.salesTotals(id).get(0);
        long count = ((Number) sales[0]).longValue();
        BigDecimal salesTotal = money((BigDecimal) sales[1]);

        BigDecimal debtCash = zero();
        BigDecimal debtOther = zero();
        for (Object[] row : clientPaymentRepo.sumByMethod(id)) {
            BigDecimal amount = money((BigDecimal) row[1]);
            if (row[0] == PaymentMethodEnum.EFECTIVO) {
                debtCash = debtCash.add(amount);
            } else {
                debtOther = debtOther.add(amount);
            }
        }

        List<CashMovement> movements = cashMovementRepo
                .findByCashSessionCashSessionIdOrderByDateAscCashMovementIdAsc(id);
        BigDecimal income = zero();
        BigDecimal withdrawals = zero();
        for (CashMovement m : movements) {
            if (m.getType() == TypeCashMovementEnum.INGRESO) {
                income = income.add(m.getAmount());
            } else {
                withdrawals = withdrawals.add(m.getAmount());
            }
        }
        BigDecimal cash = payments.getOrDefault(PaymentMethodEnum.EFECTIVO, zero());
        BigDecimal expected = money(session.getOpeningAmount()).add(cash).add(debtCash).add(income)
                .subtract(withdrawals);
        return new Totals(count, salesTotal, payments, paid, cashSessionRepo.voidedCount(id), debtCash, debtOther,
                income, withdrawals, expected, movements);
    }

    private CashSessionResponse toResponse(CashSession s) {
        Totals t = totals(s);
        boolean closed = s.getStatus() == StatusCashSessionEnum.CERRADA;
        Person p = s.getUser().getPerson();
        List<CashMovementResponse> movements = t.movements().stream()
                .map(m -> new CashMovementResponse(m.getCashMovementId(), m.getType(), m.getAmount(), m.getReason(),
                        m.getDate(), m.getCreatedBy()))
                .toList();
        return new CashSessionResponse(s.getCashSessionId(), s.getBranch().getBranchId(), s.getBranch().getName(),
                s.getUser().getUsername(), p.getFirstName() + " " + p.getLastName(), s.getStatus(), s.getOpenedAt(),
                money(s.getOpeningAmount()), s.getClosedAt(), s.getClosedBy(), t.salesCount(), t.salesTotal(),
                t.byMethod(PaymentMethodEnum.EFECTIVO), t.byMethod(PaymentMethodEnum.TARJETA),
                t.byMethod(PaymentMethodEnum.TRANSFERENCIA), t.byMethod(PaymentMethodEnum.QR),
                t.salesTotal().subtract(t.paid()), t.voidedCount(), t.debtCash(), t.debtOther(), t.income(),
                t.withdrawals(),
                closed ? s.getExpectedCash() : t.expectedCash(), s.getCountedCash(), s.getDifference(),
                s.getClosingNotes(), movements);
    }

    private CashSessionSummary toSummary(CashSession s) {
        Person p = s.getUser().getPerson();
        return new CashSessionSummary(s.getCashSessionId(), s.getBranch().getName(), s.getUser().getUsername(),
                p.getFirstName() + " " + p.getLastName(), s.getStatus(), s.getOpenedAt(), s.getClosedAt(),
                s.getOpeningAmount(), s.getExpectedCash(), s.getCountedCash(), s.getDifference());
    }
}
