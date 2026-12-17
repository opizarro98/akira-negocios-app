package ec.akira.akira_negocios.service.impl;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Locale;

import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import ec.akira.akira_negocios.error.BusinessException;
import ec.akira.akira_negocios.error.ResourceNotFoundException;
import ec.akira.akira_negocios.model.dto.common.PageResponse;
import ec.akira.akira_negocios.model.dto.common.Pages;
import ec.akira.akira_negocios.model.dto.debt.ClientDebtResponse;
import ec.akira.akira_negocios.model.dto.debt.ClientPaymentRequest;
import ec.akira.akira_negocios.model.dto.debt.ClientPaymentResponse;
import ec.akira.akira_negocios.model.entity.ClientDebt;
import ec.akira.akira_negocios.model.entity.ClientPayment;
import ec.akira.akira_negocios.model.entity.Person;
import ec.akira.akira_negocios.model.entity.Sale;
import ec.akira.akira_negocios.model.entity.User;
import ec.akira.akira_negocios.model.enumEntity.PaymentMethodEnum;
import ec.akira.akira_negocios.model.enumEntity.StatusClientDebEnum;
import ec.akira.akira_negocios.repository.ClientDebtRepo;
import ec.akira.akira_negocios.repository.ClientPaymentRepo;
import ec.akira.akira_negocios.repository.UserRepo;
import ec.akira.akira_negocios.service.BankAccountService;
import ec.akira.akira_negocios.service.CashSessionService;
import ec.akira.akira_negocios.service.ClientDebtService;
import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class ClientDebtServiceImpl implements ClientDebtService {

    private final ClientDebtRepo clientDebtRepo;
    private final ClientPaymentRepo clientPaymentRepo;
    private final UserRepo userRepo;
    private final CashSessionService cashSessionService;
    private final BankAccountService bankAccountService;

    @Override
    @Transactional(readOnly = true)
    public PageResponse<ClientDebtResponse> search(Long clientId, boolean onlyPending, String q, int page, int size) {
        String pattern = StringUtils.hasText(q) ? "%" + q.trim().toLowerCase(Locale.ROOT) + "%" : "%";
        return PageResponse.of(clientDebtRepo.search(clientId, onlyPending, pattern,
                Pages.of(page, size, Sort.unsorted())), d -> toResponse(d, null));
    }

    @Override
    @Transactional(readOnly = true)
    public ClientDebtResponse findById(Long id) {
        ClientDebt debt = clientDebtRepo.findWithRelationsByClientDebtId(id)
                .orElseThrow(() -> new ResourceNotFoundException("Deuda", id));
        return toResponse(debt, payments(id));
    }

    @Override
    @Transactional
    public ClientDebtResponse pay(Long id, ClientPaymentRequest request, String username) {
        User user = userRepo.findByUsername(username)
                .orElseThrow(() -> new ResourceNotFoundException("Usuario no encontrado"));
        // Primero la caja y luego la deuda, en el mismo orden que la venta: no se bloquean entre si.
        var session = cashSessionService.requireOpen(user, "cobrar un abono");
        ClientDebt debt = clientDebtRepo.lockById(id).orElseThrow(() -> new ResourceNotFoundException("Deuda", id));
        if (debt.getStatus() != StatusClientDebEnum.PENDIENTE) {
            throw new BusinessException(debt.getStatus() == StatusClientDebEnum.PAGADO ? "La deuda ya esta pagada"
                    : "La deuda esta anulada");
        }
        BigDecimal amount = request.amount().setScale(2, RoundingMode.HALF_UP);
        if (amount.compareTo(debt.getPendingAmount()) > 0) {
            throw new BusinessException("El abono supera el saldo pendiente ($" + debt.getPendingAmount() + ")");
        }

        ClientPayment payment = new ClientPayment();
        payment.setClientDebt(debt);
        payment.setAmount(amount);
        payment.setPaymentMethod(request.method());
        if (request.bankAccountId() != null && request.method() != PaymentMethodEnum.EFECTIVO) {
            payment.setBankAccount(bankAccountService.requireActive(request.bankAccountId()));
        }
        payment.setCashSession(session);
        payment.setUser(user);
        payment.setDate(LocalDateTime.now());
        payment.setNotes(StringUtils.hasText(request.notes()) ? request.notes().trim() : null);
        clientPaymentRepo.save(payment);

        debt.setPendingAmount(debt.getPendingAmount().subtract(amount));
        if (debt.getPendingAmount().signum() == 0) {
            debt.setStatus(StatusClientDebEnum.PAGADO);
        }
        clientDebtRepo.save(debt);
        return findById(id);
    }

    private List<ClientPaymentResponse> payments(Long debtId) {
        return clientPaymentRepo.findByClientDebtClientDebtIdOrderByDateAscClientPaymentIdAsc(debtId).stream()
                .map(p -> new ClientPaymentResponse(p.getClientPaymentId(), p.getAmount(), p.getPaymentMethod(),
                        p.getBankAccount() != null ? BankAccountService.label(p.getBankAccount()) : null, p.getDate(),
                        p.getUser().getUsername(), p.getCashSession().getCashSessionId(), p.getNotes()))
                .toList();
    }

    private static ClientDebtResponse toResponse(ClientDebt d, List<ClientPaymentResponse> payments) {
        Person p = d.getClient().getPerson();
        Sale sale = d.getSale();
        boolean voided = d.getStatus() == StatusClientDebEnum.ANULADA;
        BigDecimal paid = voided ? BigDecimal.ZERO.setScale(2) : d.getOriginalAmount().subtract(d.getPendingAmount());
        boolean overdue = d.getStatus() == StatusClientDebEnum.PENDIENTE && d.getDueDate().isBefore(LocalDate.now());
        return new ClientDebtResponse(d.getClientDebtId(), d.getClient().getClientId(), p.getIdentification(),
                p.getFirstName() + " " + p.getLastName(), sale != null ? sale.getSaleId() : null,
                sale != null ? sale.getDate() : null, sale != null ? sale.getBranch().getBranchId() : null,
                sale != null ? sale.getBranch().getName() : null, d.getOriginalAmount(), paid, d.getPendingAmount(),
                d.getDueDate(), overdue, d.getStatus(), payments);
    }
}
