package ec.akira.akira_negocios.controller;

import java.time.LocalDate;

import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import ec.akira.akira_negocios.model.dto.common.PageResponse;
import ec.akira.akira_negocios.model.dto.purchase.PayableSummary;
import ec.akira.akira_negocios.model.dto.purchase.PurchaseRequest;
import ec.akira.akira_negocios.model.dto.purchase.PurchaseRequest.PurchasePaymentRequest;
import ec.akira.akira_negocios.model.dto.purchase.PurchaseResponse;
import ec.akira.akira_negocios.service.PurchaseService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

/**
 * Compras a proveedor. El administrador y el bodeguero registran y consultan compras; los pagos
 * de las compras a credito (cuentas por pagar) solo los registra el administrador.
 */
@RestController
@RequestMapping("/purchases")
@RequiredArgsConstructor
@PreAuthorize("hasAnyRole('ADMINISTRADOR', 'BODEGUERO')")
public class PurchaseController {

    private final PurchaseService purchaseService;

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public PurchaseResponse create(@Valid @RequestBody PurchaseRequest request, Authentication auth) {
        return purchaseService.create(request, auth.getName());
    }

    @GetMapping("/{id}")
    public PurchaseResponse findById(@PathVariable Long id) {
        return purchaseService.findById(id);
    }

    /** Fechas de factura; onlyPending lista las cuentas por pagar (las que vencen primero arriba). */
    @GetMapping
    public PageResponse<PurchaseResponse> search(@RequestParam(required = false) Long branchId,
            @RequestParam(required = false) Long supplierId, @RequestParam(defaultValue = "false") boolean onlyPending,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to,
            @RequestParam(required = false) String q, @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        return purchaseService.search(branchId, supplierId, onlyPending, from, to, q, page, size);
    }

    @GetMapping("/payable")
    public PayableSummary payable(@RequestParam(required = false) Long branchId) {
        return purchaseService.payable(branchId);
    }

    @PostMapping("/{id}/payments")
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasRole('ADMINISTRADOR')")
    public PurchaseResponse pay(@PathVariable Long id, @Valid @RequestBody PurchasePaymentRequest request,
            Authentication auth) {
        return purchaseService.pay(id, request, auth.getName());
    }
}
