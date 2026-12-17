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
import ec.akira.akira_negocios.model.dto.sale.SaleRequest;
import ec.akira.akira_negocios.model.dto.sale.SaleResponse;
import ec.akira.akira_negocios.model.dto.sale.SaleSummary;
import ec.akira.akira_negocios.model.dto.sale.VoidSaleRequest;
import ec.akira.akira_negocios.service.SaleService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/sales")
@RequiredArgsConstructor
@PreAuthorize("hasAnyRole('ADMINISTRADOR', 'VENDEDOR')")
public class SaleController {

    private final SaleService saleService;

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public SaleResponse create(@Valid @RequestBody SaleRequest request, Authentication auth) {
        return saleService.create(request, auth.getName());
    }

    @PostMapping("/{id}/void")
    public SaleResponse voidSale(@PathVariable Long id, @Valid @RequestBody VoidSaleRequest request,
            Authentication auth) {
        return saleService.voidSale(id, request.reason(), auth.getName());
    }

    @GetMapping("/{id}")
    public SaleResponse findById(@PathVariable Long id) {
        return saleService.findById(id);
    }

    /** Ventas de una sucursal; sin fechas, las de hoy. */
    @GetMapping
    public PageResponse<SaleSummary> search(@RequestParam Long branchId,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to,
            @RequestParam(defaultValue = "0") int page, @RequestParam(defaultValue = "20") int size) {
        return saleService.search(branchId, from, to, page, size);
    }
}
