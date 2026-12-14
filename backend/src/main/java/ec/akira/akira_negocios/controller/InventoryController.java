package ec.akira.akira_negocios.controller;

import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import ec.akira.akira_negocios.model.dto.common.PageResponse;
import ec.akira.akira_negocios.model.dto.inventory.MovementRequest;
import ec.akira.akira_negocios.model.dto.inventory.MovementResponse;
import ec.akira.akira_negocios.model.dto.inventory.StockResponse;
import ec.akira.akira_negocios.service.InventoryService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

@RestController
@RequiredArgsConstructor
public class InventoryController {

    private static final String CAN_EDIT = "hasAnyRole('ADMINISTRADOR', 'BODEGUERO')";

    private final InventoryService inventoryService;

    /** Stock por sucursal. lowOnly=true devuelve solo productos en o bajo el stock minimo. */
    @GetMapping("/stock")
    public PageResponse<StockResponse> stock(@RequestParam Long branchId,
            @RequestParam(required = false) String q,
            @RequestParam(defaultValue = "false") boolean lowOnly,
            @RequestParam(defaultValue = "0") int page, @RequestParam(defaultValue = "50") int size) {
        return inventoryService.stock(branchId, q, lowOnly, page, size);
    }

    @PostMapping("/inventory-movements")
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize(CAN_EDIT)
    public MovementResponse register(@Valid @RequestBody MovementRequest request, Authentication auth) {
        return inventoryService.register(request, auth.getName());
    }

    @GetMapping("/inventory-movements")
    public PageResponse<MovementResponse> movements(@RequestParam Long branchId,
            @RequestParam(required = false) Long productId,
            @RequestParam(defaultValue = "0") int page, @RequestParam(defaultValue = "20") int size) {
        return inventoryService.movements(branchId, productId, page, size);
    }
}
