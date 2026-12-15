package ec.akira.akira_negocios.controller;

import java.time.LocalDate;

import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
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

import ec.akira.akira_negocios.model.dto.cash.CashCloseRequest;
import ec.akira.akira_negocios.model.dto.cash.CashMovementRequest;
import ec.akira.akira_negocios.model.dto.cash.CashOpenRequest;
import ec.akira.akira_negocios.model.dto.cash.CashSessionResponse;
import ec.akira.akira_negocios.model.dto.cash.CashSessionSummary;
import ec.akira.akira_negocios.model.dto.common.PageResponse;
import ec.akira.akira_negocios.service.CashSessionService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

/** Caja por turno: apertura, ingresos y retiros de efectivo, cierre con arqueo e historial. */
@RestController
@RequestMapping("/cash-sessions")
@RequiredArgsConstructor
@PreAuthorize("hasAnyRole('ADMINISTRADOR', 'VENDEDOR')")
public class CashSessionController {

    private final CashSessionService cashSessionService;

    /** Caja abierta del usuario; 204 sin contenido si no tiene una. */
    @GetMapping("/current")
    public ResponseEntity<CashSessionResponse> current(Authentication auth) {
        return cashSessionService.current(auth.getName()).map(ResponseEntity::ok)
                .orElseGet(() -> ResponseEntity.noContent().build());
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public CashSessionResponse open(@Valid @RequestBody CashOpenRequest request, Authentication auth) {
        return cashSessionService.open(request, auth.getName());
    }

    @PostMapping("/{id}/movements")
    @ResponseStatus(HttpStatus.CREATED)
    public CashSessionResponse addMovement(@PathVariable Long id, @Valid @RequestBody CashMovementRequest request,
            Authentication auth) {
        return cashSessionService.addMovement(id, request, auth.getName());
    }

    @PostMapping("/{id}/close")
    public CashSessionResponse close(@PathVariable Long id, @Valid @RequestBody CashCloseRequest request,
            Authentication auth) {
        return cashSessionService.close(id, request, auth.getName());
    }

    @GetMapping("/{id}")
    public CashSessionResponse findById(@PathVariable Long id, Authentication auth) {
        return cashSessionService.findById(id, auth.getName());
    }

    /** Historial de cajas abiertas entre dos fechas (sin fechas, hoy). branchId es opcional. */
    @GetMapping
    public PageResponse<CashSessionSummary> search(@RequestParam(required = false) Long branchId,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to,
            @RequestParam(defaultValue = "0") int page, @RequestParam(defaultValue = "20") int size,
            Authentication auth) {
        return cashSessionService.search(branchId, from, to, page, size, auth.getName());
    }
}
