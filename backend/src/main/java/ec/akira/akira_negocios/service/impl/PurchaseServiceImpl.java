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
import ec.akira.akira_negocios.error.DuplicateResourceException;
import ec.akira.akira_negocios.error.ResourceNotFoundException;
import ec.akira.akira_negocios.model.dto.common.PageResponse;
import ec.akira.akira_negocios.model.dto.common.Pages;
import ec.akira.akira_negocios.model.dto.purchase.PayableSummary;
import ec.akira.akira_negocios.model.dto.purchase.PurchaseRequest;
import ec.akira.akira_negocios.model.dto.purchase.PurchaseRequest.PurchaseLineRequest;
import ec.akira.akira_negocios.model.dto.purchase.PurchaseRequest.PurchasePaymentRequest;
import ec.akira.akira_negocios.model.dto.purchase.PurchaseResponse;
import ec.akira.akira_negocios.model.entity.Branch;
import ec.akira.akira_negocios.model.entity.Product;
import ec.akira.akira_negocios.model.entity.Purchase;
import ec.akira.akira_negocios.model.entity.PurchaseDetail;
import ec.akira.akira_negocios.model.entity.Supplier;
import ec.akira.akira_negocios.model.entity.SupplierPayment;
import ec.akira.akira_negocios.model.entity.User;
import ec.akira.akira_negocios.model.enumEntity.PaymentMethodEnum;
import ec.akira.akira_negocios.model.enumEntity.StatusPurchaseEnum;
import ec.akira.akira_negocios.model.enumEntity.TypeInventoryMovementEnum;
import ec.akira.akira_negocios.repository.ProductRepo;
import ec.akira.akira_negocios.repository.PurchaseRepo;
import ec.akira.akira_negocios.repository.SupplierPaymentRepo;
import ec.akira.akira_negocios.repository.SupplierRepo;
import ec.akira.akira_negocios.repository.UserRepo;
import ec.akira.akira_negocios.service.BankAccountService;
import ec.akira.akira_negocios.service.BranchService;
import ec.akira.akira_negocios.service.CashSessionService;
import ec.akira.akira_negocios.service.InventoryService;
import ec.akira.akira_negocios.service.PurchaseService;
import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class PurchaseServiceImpl implements PurchaseService {

    private static final BigDecimal HUNDRED = BigDecimal.valueOf(100);
    /** Plazo cuando el proveedor no tiene dias de credito configurados. */
    private static final int DEFAULT_CREDIT_DAYS = 30;

    private final PurchaseRepo purchaseRepo;
    private final SupplierPaymentRepo supplierPaymentRepo;
    private final SupplierRepo supplierRepo;
    private final ProductRepo productRepo;
    private final UserRepo userRepo;
    private final BranchService branchService;
    private final InventoryService inventoryService;
    private final CashSessionService cashSessionService;
    private final BankAccountService bankAccountService;
    private final SellerBranchPolicy branchPolicy;

    @Override
    @Transactional
    public PurchaseResponse create(PurchaseRequest request, String username) {
        User user = user(username);
        Branch branch = branchService.requireActive(request.branchId());
        branchPolicy.check(user, branch, "registrar compras");
        Supplier supplier = supplierRepo.findById(request.supplierId())
                .orElseThrow(() -> new ResourceNotFoundException("Proveedor", request.supplierId()));
        if (!Boolean.TRUE.equals(supplier.getActive())) {
            throw new BusinessException("El proveedor " + supplier.getCompanyName() + " esta desactivado");
        }
        String invoice = StringUtils.hasText(request.invoiceNumber()) ? request.invoiceNumber().trim() : null;
        if (invoice != null && purchaseRepo.existsBySupplierSupplierIdAndInvoiceNumberIgnoreCase(
                supplier.getSupplierId(), invoice)) {
            throw new DuplicateResourceException("La factura " + invoice + " de " + supplier.getCompanyName()
                    + " ya esta registrada");
        }

        Purchase purchase = new Purchase();
        purchase.setSupplier(supplier);
        purchase.setBranch(branch);
        purchase.setUser(user);
        purchase.setInvoiceNumber(invoice);
        purchase.setInvoiceDate(request.invoiceDate());
        purchase.setRemarks(StringUtils.hasText(request.remarks()) ? request.remarks().trim() : null);

        BigDecimal subtotal = zero();
        BigDecimal taxTotal = zero();
        for (PurchaseLineRequest line : request.lines()) {
            Product product = productRepo.findById(line.productId())
                    .orElseThrow(() -> new ResourceNotFoundException("Producto", line.productId()));
            if (!Boolean.TRUE.equals(product.getActive())) {
                throw new BusinessException("El producto " + product.getName() + " esta inactivo");
            }
            BigDecimal cost = line.unitCost().setScale(2, RoundingMode.HALF_UP);
            PurchaseDetail detail = new PurchaseDetail();
            detail.setPurchase(purchase);
            detail.setProduct(product);
            detail.setQuantity(line.quantity());
            detail.setUnitCost(cost);
            detail.setPreviousCost(product.getPurchasePrice());
            detail.setTaxRate(product.getTaxRate());
            detail.setSubtotal(cost.multiply(BigDecimal.valueOf(line.quantity())).setScale(2, RoundingMode.HALF_UP));
            detail.setTaxAmount(SaleServiceImpl.tax(detail.getSubtotal(), product.getTaxRate()));
            purchase.getDetails().add(detail);
            subtotal = subtotal.add(detail.getSubtotal());
            taxTotal = taxTotal.add(detail.getTaxAmount());

            // Ultimo costo; si el producto no tiene proveedor habitual, queda este.
            product.setPurchasePrice(cost);
            if (product.getSupplier() == null) {
                product.setSupplier(supplier);
            }
        }
        BigDecimal total = subtotal.add(taxTotal);
        purchase.setSubtotal(subtotal);
        purchase.setTaxTotal(taxTotal);
        purchase.setTotal(total);
        purchase.setPendingAmount(total);
        purchase.setStatus(total.signum() == 0 ? StatusPurchaseEnum.PAGADA : StatusPurchaseEnum.PENDIENTE);

        if (request.credit()) {
            LocalDate due = request.dueDate() != null ? request.dueDate()
                    : request.invoiceDate().plusDays(supplier.getCreditDays() > 0 ? supplier.getCreditDays()
                            : DEFAULT_CREDIT_DAYS);
            if (due.isBefore(request.invoiceDate())) {
                throw new BusinessException("El vencimiento no puede ser anterior a la fecha de la factura");
            }
            purchase.setDueDate(due);
        } else if (request.payment() == null && total.signum() > 0) {
            throw new BusinessException("Indique la forma de pago de la compra al contado");
        }
        purchaseRepo.save(purchase);

        String reason = "Compra #" + purchase.getPurchaseId() + (invoice != null ? " - Factura " + invoice : "");
        for (PurchaseDetail d : purchase.getDetails()) {
            inventoryService.move(branch, d.getProduct(), user, TypeInventoryMovementEnum.ENTRADA, d.getQuantity(),
                    reason);
        }
        if (!request.credit() && total.signum() > 0) {
            registerPayment(purchase, request.payment(), total, user);
        }
        return findById(purchase.getPurchaseId());
    }

    @Override
    @Transactional
    public PurchaseResponse pay(Long id, PurchasePaymentRequest request, String username) {
        User user = user(username);
        Purchase purchase = purchaseRepo.lockById(id).orElseThrow(() -> new ResourceNotFoundException("Compra", id));
        if (purchase.getStatus() == StatusPurchaseEnum.PAGADA) {
            throw new BusinessException("La compra ya esta pagada");
        }
        if (request.amount() == null) {
            throw new BusinessException("Indique el monto del pago");
        }
        BigDecimal amount = request.amount().setScale(2, RoundingMode.HALF_UP);
        if (amount.compareTo(purchase.getPendingAmount()) > 0) {
            throw new BusinessException("El pago supera el saldo pendiente ($" + purchase.getPendingAmount() + ")");
        }
        registerPayment(purchase, request, amount, user);
        return findById(id);
    }

    @Override
    @Transactional(readOnly = true)
    public PurchaseResponse findById(Long id) {
        Purchase p = purchaseRepo.findWithRelationsByPurchaseId(id)
                .orElseThrow(() -> new ResourceNotFoundException("Compra", id));
        List<PurchaseResponse.Line> lines = p.getDetails().stream().map(PurchaseServiceImpl::toLine).toList();
        List<PurchaseResponse.Payment> payments = supplierPaymentRepo
                .findByPurchasePurchaseIdOrderByDateAscSupplierPaymentIdAsc(id).stream()
                .map(sp -> new PurchaseResponse.Payment(sp.getSupplierPaymentId(), sp.getAmount(),
                        sp.getPaymentMethod(),
                        sp.getBankAccount() != null ? BankAccountService.label(sp.getBankAccount()) : null,
                        sp.getDate(), sp.getUser().getUsername(),
                        sp.getCashSession() != null ? sp.getCashSession().getCashSessionId() : null, sp.getNotes()))
                .toList();
        return toResponse(p, lines, payments);
    }

    @Override
    @Transactional(readOnly = true)
    public PageResponse<PurchaseResponse> search(Long branchId, Long supplierId, boolean onlyPending, LocalDate from,
            LocalDate to, String q, int page, int size) {
        String pattern = StringUtils.hasText(q) ? "%" + q.trim().toLowerCase(Locale.ROOT) + "%" : "%";
        Sort sort = onlyPending
                ? Sort.by(Sort.Order.asc("dueDate"), Sort.Order.asc("purchaseId"))
                : Sort.by(Sort.Order.desc("invoiceDate"), Sort.Order.desc("purchaseId"));
        return PageResponse.of(purchaseRepo.search(branchId, supplierId, onlyPending,
                from != null ? from : LocalDate.of(2000, 1, 1), to != null ? to : LocalDate.of(2999, 12, 31), pattern,
                Pages.of(page, size, sort)), p -> toResponse(p, null, null));
    }

    @Override
    @Transactional(readOnly = true)
    public PayableSummary payable(Long branchId) {
        Object[] row = purchaseRepo.payable(branchId, LocalDate.now()).get(0);
        return new PayableSummary(((Number) row[0]).longValue(), money((BigDecimal) row[1]),
                ((Number) row[2]).longValue(), money((BigDecimal) row[3]));
    }

    // ---- apoyo ----

    /** Guarda el pago, saca el efectivo de la caja si corresponde y baja el saldo de la compra. */
    private void registerPayment(Purchase purchase, PurchasePaymentRequest request, BigDecimal amount, User user) {
        SupplierPayment payment = new SupplierPayment();
        payment.setPurchase(purchase);
        payment.setSupplier(purchase.getSupplier());
        payment.setUser(user);
        payment.setAmount(amount);
        payment.setPaymentMethod(request.method());
        payment.setDate(LocalDateTime.now());
        payment.setNotes(StringUtils.hasText(request.notes()) ? request.notes().trim() : null);
        if (request.fromCash()) {
            if (request.method() != PaymentMethodEnum.EFECTIVO) {
                throw new BusinessException("Solo un pago en efectivo puede salir de la caja");
            }
            String reason = "Pago a " + purchase.getSupplier().getCompanyName() + " - Compra #"
                    + purchase.getPurchaseId();
            payment.setCashSession(cashSessionService.withdrawCash(user, amount, truncate(reason, 255), "pagar"));
        }
        if (request.bankAccountId() != null && request.method() != PaymentMethodEnum.EFECTIVO) {
            payment.setBankAccount(bankAccountService.requireActive(request.bankAccountId()));
        }
        supplierPaymentRepo.save(payment);

        purchase.setPendingAmount(purchase.getPendingAmount().subtract(amount));
        if (purchase.getPendingAmount().signum() == 0) {
            purchase.setStatus(StatusPurchaseEnum.PAGADA);
        }
        purchaseRepo.save(purchase);
    }

    private User user(String username) {
        return userRepo.findByUsername(username)
                .orElseThrow(() -> new ResourceNotFoundException("Usuario no encontrado"));
    }

    private static PurchaseResponse.Line toLine(PurchaseDetail d) {
        Product product = d.getProduct();
        BigDecimal retail = product.getRetailPrice();
        BigDecimal margin = retail != null && retail.signum() > 0
                ? retail.subtract(d.getUnitCost()).multiply(HUNDRED).divide(retail, 1, RoundingMode.HALF_UP)
                : null;
        return new PurchaseResponse.Line(product.getProductId(), product.getName(), product.getBarcode(),
                d.getQuantity(), d.getUnitCost(), d.getPreviousCost(), d.getTaxRate(), d.getSubtotal(),
                d.getTaxAmount(), d.getSubtotal().add(d.getTaxAmount()), retail, margin);
    }

    private static PurchaseResponse toResponse(Purchase p, List<PurchaseResponse.Line> lines,
            List<PurchaseResponse.Payment> payments) {
        Supplier s = p.getSupplier();
        boolean overdue = p.getStatus() == StatusPurchaseEnum.PENDIENTE && p.getDueDate() != null
                && p.getDueDate().isBefore(LocalDate.now());
        int items = lines != null ? lines.size() : p.getDetails().size();
        return new PurchaseResponse(p.getPurchaseId(), s.getSupplierId(), s.getCompanyName(),
                s.getPerson().getIdentification(), p.getBranch().getBranchId(), p.getBranch().getName(),
                p.getUser().getUsername(), p.getCreatedAt(), p.getInvoiceNumber(), p.getInvoiceDate(), items,
                p.getSubtotal(), p.getTaxTotal(), p.getTotal(), p.getTotal().subtract(p.getPendingAmount()),
                p.getPendingAmount(), p.getStatus(), p.getDueDate(), overdue, p.getRemarks(), lines, payments);
    }

    private static BigDecimal money(BigDecimal value) {
        return value.setScale(2, RoundingMode.HALF_UP);
    }

    private static BigDecimal zero() {
        return BigDecimal.ZERO.setScale(2);
    }

    private static String truncate(String text, int max) {
        return text.length() <= max ? text : text.substring(0, max);
    }
}
