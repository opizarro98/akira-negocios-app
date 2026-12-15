package ec.akira.akira_negocios.service;

import ec.akira.akira_negocios.model.dto.common.PageResponse;
import ec.akira.akira_negocios.model.dto.inventory.MovementRequest;
import ec.akira.akira_negocios.model.dto.inventory.MovementResponse;
import ec.akira.akira_negocios.model.dto.inventory.StockResponse;
import ec.akira.akira_negocios.model.entity.Branch;
import ec.akira.akira_negocios.model.entity.InventoryMovement;
import ec.akira.akira_negocios.model.entity.Product;
import ec.akira.akira_negocios.model.entity.User;
import ec.akira.akira_negocios.model.enumEntity.TypeInventoryMovementEnum;

public interface InventoryService {

    PageResponse<StockResponse> stock(Long branchId, String q, boolean lowOnly, int page, int size);

    MovementResponse register(MovementRequest request, String username);

    /**
     * Registra una entrada o salida bloqueando la fila de stock. Falla con 422 si la salida
     * deja el stock en negativo. Lo usan los movimientos manuales, la importacion y las ventas.
     */
    InventoryMovement move(Branch branch, Product product, User user, TypeInventoryMovementEnum type, int quantity,
            String reason);

    PageResponse<MovementResponse> movements(Long branchId, Long productId, int page, int size);
}
