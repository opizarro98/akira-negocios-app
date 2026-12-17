package ec.akira.akira_negocios.controller;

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
import ec.akira.akira_negocios.model.dto.debt.ClientDebtResponse;
import ec.akira.akira_negocios.model.dto.debt.ClientPaymentRequest;
import ec.akira.akira_negocios.service.ClientDebtService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

/** Cuentas por cobrar: deudas de clientes y abonos. */
@RestController
@RequestMapping("/client-debts")
@RequiredArgsConstructor
@PreAuthorize("hasAnyRole('ADMINISTRADOR', 'VENDEDOR')")
public class ClientDebtController {

    private final ClientDebtService clientDebtService;

    /** Por defecto solo las pendientes; q busca por nombre o identificacion del cliente. */
    @GetMapping
    public PageResponse<ClientDebtResponse> search(@RequestParam(required = false) Long clientId,
            @RequestParam(defaultValue = "true") boolean onlyPending, @RequestParam(required = false) String q,
            @RequestParam(defaultValue = "0") int page, @RequestParam(defaultValue = "20") int size) {
        return clientDebtService.search(clientId, onlyPending, q, page, size);
    }

    @GetMapping("/{id}")
    public ClientDebtResponse findById(@PathVariable Long id) {
        return clientDebtService.findById(id);
    }

    @PostMapping("/{id}/payments")
    @ResponseStatus(HttpStatus.CREATED)
    public ClientDebtResponse pay(@PathVariable Long id, @Valid @RequestBody ClientPaymentRequest request,
            Authentication auth) {
        return clientDebtService.pay(id, request, auth.getName());
    }
}
