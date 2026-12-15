package ec.akira.akira_negocios.service.impl;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import ec.akira.akira_negocios.error.BusinessException;
import ec.akira.akira_negocios.error.ResourceNotFoundException;
import ec.akira.akira_negocios.model.dto.common.PageResponse;
import ec.akira.akira_negocios.model.dto.common.Pages;
import ec.akira.akira_negocios.model.dto.sale.SaleRequest;
import ec.akira.akira_negocios.model.dto.sale.SaleRequest.SaleLineRequest;
import ec.akira.akira_negocios.model.dto.sale.SaleRequest.SalePaymentRequest;
import ec.akira.akira_negocios.model.dto.sale.SaleResponse;
import ec.akira.akira_negocios.model.dto.sale.SaleSummary;
import ec.akira.akira_negocios.model.entity.BankAccount;
import ec.akira.akira_negocios.model.entity.Branch;
import ec.akira.akira_negocios.model.entity.Client;
import ec.akira.akira_negocios.model.entity.ClientDebt;
import ec.akira.akira_negocios.model.entity.Person;
import ec.akira.akira_negocios.model.entity.Product;
import ec.akira.akira_negocios.model.entity.Sale;
import ec.akira.akira_negocios.model.entity.SaleDetail;
import ec.akira.akira_negocios.model.entity.SalePayment;
import ec.akira.akira_negocios.model.entity.User;
import ec.akira.akira_negocios.model.enumEntity.PaymentMethodEnum;
import ec.akira.akira_negocios.model.enumEntity.RolUserEnum;
import ec.akira.akira_negocios.model.enumEntity.StatusClientDebEnum;
import ec.akira.akira_negocios.model.enumEntity.StatusSaleEnum;
import ec.akira.akira_negocios.model.enumEntity.TypeInventoryMovementEnum;
import ec.akira.akira_negocios.repository.BankAccountRepo;
import ec.akira.akira_negocios.repository.ClientDebtRepo;
import ec.akira.akira_negocios.repository.ClientRepo;
import ec.akira.akira_negocios.repository.EmployeeRepo;
import ec.akira.akira_negocios.repository.ProductRepo;
import ec.akira.akira_negocios.repository.SaleRepo;
import ec.akira.akira_negocios.repository.UserRepo;
import ec.akira.akira_negocios.service.BranchService;
import ec.akira.akira_negocios.service.InventoryService;
import ec.akira.akira_negocios.service.SaleService;
import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class SaleServiceImpl implements SaleService {

    public static final String CONSUMIDOR_FINAL = "9999999999999";
    private static final int DEFAULT_CREDIT_DAYS = 30;
    private static final BigDecimal HUNDRED = BigDecimal.valueOf(100);

    private final SaleRepo saleRepo;
    private final ProductRepo productRepo;
    private final ClientRepo clientRepo;
    private final ClientDebtRepo clientDebtRepo;
    private final BankAccountRepo bankAccountRepo;
    private final UserRepo userRepo;
    private final EmployeeRepo employeeRepo;
    private final BranchService branchService;
    private final InventoryService inventoryService;

    @Override
    @Transactional
    public SaleResponse create(SaleRequest request, String username) {
        User user = userRepo.findByUsername(username)
                .orElseThrow(() -> new ResourceNotFoundException("Usuario no encontrado"));
        Branch branch = branchService.requireActive(request.branchId());
        checkBranchAllowed(user, branch);
        Client client = resolveClient(request.clientId());

        Sale sale = new Sale();
        sale.setDate(LocalDateTime.now());
        sale.setBranch(branch);
        sale.setClient(client);
        sale.setUser(user);
        sale.setRemarks(StringUtils.hasText(request.remarks()) ? request.remarks().trim() : null);

        // Lineas: el mismo producto en varias lineas se suma en una sola.
        Map<Long, int[]> quantities = new LinkedHashMap<>();
        Map<Long, BigDecimal> discounts = new LinkedHashMap<>();
        for (SaleLineRequest line : request.lines()) {
            quantities.computeIfAbsent(line.productId(), k -> new int[1])[0] += line.quantity();
            discounts.merge(line.productId(), line.discount() != null ? line.discount() : BigDecimal.ZERO,
                    BigDecimal::add);
        }
        Map<Long, Product> products = productRepo.findAllById(quantities.keySet()).stream()
                .collect(Collectors.toMap(Product::getProductId, Function.identity()));

        BigDecimal subtotal = BigDecimal.ZERO;
        BigDecimal discountTotal = BigDecimal.ZERO;
        BigDecimal taxTotal = BigDecimal.ZERO;
        for (Map.Entry<Long, int[]> entry : quantities.entrySet()) {
            Product product = products.get(entry.getKey());
            if (product == null) {
                throw new ResourceNotFoundException("Producto", entry.getKey());
            }
            if (!Boolean.TRUE.equals(product.getActive())) {
                throw new BusinessException("El producto " + product.getName() + " esta inactivo");
            }
            int quantity = entry.getValue()[0];
            BigDecimal discount = discounts.get(entry.getKey()).setScale(2, RoundingMode.HALF_UP);
            BigDecimal gross = product.getRetailPrice().multiply(BigDecimal.valueOf(quantity));
            if (discount.compareTo(gross) > 0) {
                throw new BusinessException("El descuento de " + product.getName() + " supera el valor de la linea");
            }
            SaleDetail detail = new SaleDetail();
            detail.setSale(sale);
            detail.setProduct(product);
            detail.setQuantity(quantity);
            detail.setUnitPrice(product.getRetailPrice());
            detail.setDiscount(discount);
            detail.setSubtotal(gross.subtract(discount).setScale(2, RoundingMode.HALF_UP));
            detail.setTaxRate(product.getTaxRate());
            detail.setTaxAmount(tax(detail.getSubtotal(), product.getTaxRate()));
            sale.getSaleDetails().add(detail);

            subtotal = subtotal.add(detail.getSubtotal());
            discountTotal = discountTotal.add(discount);
            taxTotal = taxTotal.add(detail.getTaxAmount());
        }
        BigDecimal total = subtotal.add(taxTotal);
        sale.setSubtotal(subtotal);
        sale.setDiscountTotal(discountTotal);
        sale.setTaxTotal(taxTotal);
        sale.setTotal(total);

        // Pagos.
        BigDecimal paid = BigDecimal.ZERO;
        BigDecimal cashPaid = BigDecimal.ZERO;
        List<SalePaymentRequest> payments = request.payments() != null ? request.payments() : List.of();
        for (SalePaymentRequest p : payments) {
            SalePayment payment = new SalePayment();
            payment.setSale(sale);
            payment.setPaymentMethod(p.method());
            payment.setAmount(p.amount());
            if (p.bankAccountId() != null && p.method() != PaymentMethodEnum.EFECTIVO) {
                BankAccount account = bankAccountRepo.findById(p.bankAccountId())
                        .orElseThrow(() -> new ResourceNotFoundException("Cuenta bancaria", p.bankAccountId()));
                payment.setBankAccount(account);
            }
            sale.getSalePayments().add(payment);
            paid = paid.add(p.amount());
            if (p.method() == PaymentMethodEnum.EFECTIVO) {
                cashPaid = cashPaid.add(p.amount());
            }
        }
        if (paid.compareTo(total) > 0) {
            throw new BusinessException("Los pagos ($" + paid + ") superan el total de la venta ($" + total
                    + "). El cambio se calcula con el efectivo recibido");
        }
        if (request.cashReceived() != null) {
            if (request.cashReceived().compareTo(cashPaid) < 0) {
                throw new BusinessException("El efectivo recibido es menor que el pago en efectivo");
            }
            sale.setCashReceived(request.cashReceived());
        }

        BigDecimal pending = total.subtract(paid);
        ClientDebt debt = null;
        if (pending.signum() == 0) {
            sale.setStatus(StatusSaleEnum.PAID);
        } else if (!request.credit()) {
            throw new BusinessException("Faltan $" + pending + " por cobrar. Agregue un pago o marque la venta a credito");
        } else {
            sale.setStatus(StatusSaleEnum.CREDIT);
            debt = creditDebt(client, pending, request.creditDays());
            debt.setSale(sale);
        }

        Sale saved = saleRepo.save(sale);
        if (debt != null) {
            clientDebtRepo.save(debt);
        }

        // Stock: en orden de producto para que dos ventas simultaneas no se bloqueen entre si.
        String reason = "Venta #" + saved.getSaleId();
        saved.getSaleDetails().stream()
                .sorted((a, b) -> a.getProduct().getProductId().compareTo(b.getProduct().getProductId()))
                .forEach(d -> inventoryService.move(branch, d.getProduct(), user, TypeInventoryMovementEnum.SALIDA,
                        d.getQuantity(), reason));

        return toResponse(saved, debt);
    }

    @Override
    @Transactional(readOnly = true)
    public SaleResponse findById(Long id) {
        Sale sale = saleRepo.findWithRelationsBySaleId(id)
                .orElseThrow(() -> new ResourceNotFoundException("Venta", id));
        return toResponse(sale, clientDebtRepo.findFirstBySaleSaleId(id).orElse(null));
    }

    @Override
    @Transactional(readOnly = true)
    public PageResponse<SaleSummary> search(Long branchId, LocalDate from, LocalDate to, int page, int size) {
        LocalDate start = from != null ? from : LocalDate.now();
        LocalDate end = to != null ? to : start;
        if (end.isBefore(start)) {
            throw new BusinessException("La fecha final es anterior a la inicial");
        }
        return PageResponse.of(saleRepo.search(branchId, start.atStartOfDay(), end.plusDays(1).atStartOfDay(),
                Pages.of(page, size, Sort.unsorted())), Function.identity());
    }

    /** Un vendedor solo vende en su sucursal; el administrador, en cualquiera. */
    private void checkBranchAllowed(User user, Branch branch) {
        boolean admin = user.getUserRoles().stream().anyMatch(r -> r.getRole() == RolUserEnum.ADMINISTRADOR);
        if (admin) {
            return;
        }
        employeeRepo.findFirstByPersonPersonId(user.getPerson().getPersonId())
                .map(e -> e.getBranch())
                .filter(own -> own != null && !own.getBranchId().equals(branch.getBranchId()))
                .ifPresent(own -> {
                    throw new BusinessException("Solo puede vender en su sucursal (" + own.getName() + ")");
                });
    }

    private Client resolveClient(Long clientId) {
        Client client = clientId != null
                ? clientRepo.findById(clientId).orElseThrow(() -> new ResourceNotFoundException("Cliente", clientId))
                : clientRepo.findByPersonIdentification(CONSUMIDOR_FINAL)
                        .orElseThrow(() -> new ResourceNotFoundException("No existe el cliente Consumidor final"));
        if (!Boolean.TRUE.equals(client.getActive())) {
            throw new BusinessException("El cliente esta inactivo");
        }
        return client;
    }

    private ClientDebt creditDebt(Client client, BigDecimal amount, Integer creditDays) {
        if (CONSUMIDOR_FINAL.equals(client.getPerson().getIdentification())) {
            throw new BusinessException("Para vender a credito elija un cliente con nombre y cedula");
        }
        if (client.getCreditLimit() != null) {
            BigDecimal owed = clientDebtRepo.sumPending(client.getClientId(), StatusClientDebEnum.PENDIENTE);
            BigDecimal available = client.getCreditLimit().subtract(owed);
            if (amount.compareTo(available) > 0) {
                throw new BusinessException("El credito supera el cupo del cliente: disponible $"
                        + available.max(BigDecimal.ZERO).setScale(2, RoundingMode.HALF_UP));
            }
        }
        ClientDebt debt = new ClientDebt();
        debt.setClient(client);
        debt.setPendingAmount(amount);
        debt.setDueDate(LocalDate.now().plusDays(creditDays != null ? creditDays : DEFAULT_CREDIT_DAYS));
        debt.setStatus(StatusClientDebEnum.PENDIENTE);
        return debt;
    }

    static BigDecimal tax(BigDecimal base, BigDecimal rate) {
        return base.multiply(rate).divide(HUNDRED, 2, RoundingMode.HALF_UP);
    }

    private static SaleResponse toResponse(Sale s, ClientDebt debt) {
        BigDecimal taxed = BigDecimal.ZERO;
        BigDecimal zero = BigDecimal.ZERO;
        List<SaleResponse.Line> lines = new ArrayList<>();
        for (SaleDetail d : s.getSaleDetails()) {
            if (d.getTaxRate().signum() > 0) {
                taxed = taxed.add(d.getSubtotal());
            } else {
                zero = zero.add(d.getSubtotal());
            }
            Product p = d.getProduct();
            BigDecimal unitWithTax = d.getUnitPrice().add(tax(d.getUnitPrice(), d.getTaxRate()));
            lines.add(new SaleResponse.Line(p.getProductId(), p.getName(), p.getBarcode(), d.getQuantity(),
                    d.getUnitPrice(), unitWithTax, d.getDiscount(), d.getSubtotal(), d.getTaxRate(),
                    d.getTaxAmount(), d.getSubtotal().add(d.getTaxAmount())));
        }
        List<SaleResponse.Payment> payments = s.getSalePayments().stream()
                .map(p -> new SaleResponse.Payment(p.getPaymentMethod(), p.getAmount(),
                        p.getBankAccount() != null ? p.getBankAccount().getBankAccountId() : null))
                .toList();
        BigDecimal change = null;
        if (s.getCashReceived() != null) {
            BigDecimal cash = s.getSalePayments().stream()
                    .filter(p -> p.getPaymentMethod() == PaymentMethodEnum.EFECTIVO)
                    .map(SalePayment::getAmount).reduce(BigDecimal.ZERO, BigDecimal::add);
            change = s.getCashReceived().subtract(cash);
        }
        Person cp = s.getClient() != null ? s.getClient().getPerson() : null;
        Person up = s.getUser().getPerson();
        return new SaleResponse(s.getSaleId(), s.getDate(), s.getStatus(), s.getBranch().getBranchId(),
                s.getBranch().getName(), s.getClient() != null ? s.getClient().getClientId() : null,
                cp != null ? cp.getIdentification() : null,
                cp != null ? cp.getFirstName() + " " + cp.getLastName() : null,
                s.getUser().getUsername(), up.getFirstName() + " " + up.getLastName(),
                taxed, zero, s.getSubtotal(), s.getDiscountTotal(), s.getTaxTotal(), s.getTotal(),
                s.getCashReceived(), change, debt != null ? debt.getPendingAmount() : null,
                debt != null ? debt.getDueDate() : null, s.getRemarks(), lines, payments);
    }
}
