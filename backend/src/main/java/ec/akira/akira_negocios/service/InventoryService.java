package ec.akira.akira_negocios.service;

import ec.akira.akira_negocios.model.dto.common.PageResponse;
import ec.akira.akira_negocios.model.dto.inventory.MovementRequest;
import ec.akira.akira_negocios.model.dto.inventory.MovementResponse;
import ec.akira.akira_negocios.model.dto.inventory.StockResponse;

public interface InventoryService {

    PageResponse<StockResponse> stock(Long branchId, String q, boolean lowOnly, int page, int size);

    MovementResponse register(MovementRequest request, String username);

    PageResponse<MovementResponse> movements(Long branchId, Long productId, int page, int size);
}
