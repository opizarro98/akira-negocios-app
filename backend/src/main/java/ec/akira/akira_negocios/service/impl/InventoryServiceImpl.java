package ec.akira.akira_negocios.service.impl;

import java.time.LocalDateTime;

import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import ec.akira.akira_negocios.error.BusinessException;
import ec.akira.akira_negocios.error.ResourceNotFoundException;
import ec.akira.akira_negocios.model.dto.common.PageResponse;
import ec.akira.akira_negocios.model.dto.common.Pages;
import ec.akira.akira_negocios.model.dto.inventory.MovementRequest;
import ec.akira.akira_negocios.model.dto.inventory.MovementResponse;
import ec.akira.akira_negocios.model.dto.inventory.StockResponse;
import ec.akira.akira_negocios.model.dto.inventory.StockRow;
import ec.akira.akira_negocios.model.entity.Branch;
import ec.akira.akira_negocios.model.entity.BranchProduct;
import ec.akira.akira_negocios.model.entity.InventoryMovement;
import ec.akira.akira_negocios.model.entity.Product;
import ec.akira.akira_negocios.model.entity.User;
import ec.akira.akira_negocios.model.enumEntity.TypeInventoryMovementEnum;
import ec.akira.akira_negocios.repository.BranchProductRepo;
import ec.akira.akira_negocios.repository.InventoryMovementRepo;
import ec.akira.akira_negocios.repository.ProductRepo;
import ec.akira.akira_negocios.repository.UserRepo;
import ec.akira.akira_negocios.service.BranchService;
import ec.akira.akira_negocios.service.InventoryService;
import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class InventoryServiceImpl implements InventoryService {

    private final BranchProductRepo branchProductRepo;
    private final InventoryMovementRepo movementRepo;
    private final ProductRepo productRepo;
    private final UserRepo userRepo;
    private final BranchService branchService;

    @Override
    @Transactional(readOnly = true)
    public PageResponse<StockResponse> stock(Long branchId, String q, boolean lowOnly, int page, int size) {
        branchService.requireActive(branchId);
        String term = StringUtils.hasText(q) ? q.trim() : null;
        return PageResponse.of(branchProductRepo.findStock(branchId, term, lowOnly, Pages.of(page, size, Sort.unsorted())),
                InventoryServiceImpl::toStock);
    }

    @Override
    @Transactional
    public MovementResponse register(MovementRequest request, String username) {
        Branch branch = branchService.requireActive(request.branchId());
        Product product = productRepo.findById(request.productId())
                .orElseThrow(() -> new ResourceNotFoundException("Producto", request.productId()));
        if (!Boolean.TRUE.equals(product.getActive())) {
            throw new BusinessException("El producto esta inactivo");
        }
        User user = userRepo.findByUsername(username)
                .orElseThrow(() -> new ResourceNotFoundException("Usuario no encontrado"));
        return toMovement(move(branch, product, user, request.type(), request.quantity(), request.reason().trim()));
    }

    @Override
    @Transactional
    public InventoryMovement move(Branch branch, Product product, User user, TypeInventoryMovementEnum type,
            int quantity, String reason) {
        BranchProduct bp = branchProductRepo.findForUpdate(product.getProductId(), branch.getBranchId())
                .orElseGet(() -> {
                    BranchProduct created = new BranchProduct();
                    created.setBranch(branch);
                    created.setProduct(product);
                    created.setStock(0);
                    return created;
                });

        int newStock = type == TypeInventoryMovementEnum.ENTRADA
                ? bp.getStock() + quantity
                : bp.getStock() - quantity;
        if (newStock < 0) {
            throw new BusinessException("Stock insuficiente: hay " + bp.getStock() + " unidades de "
                    + product.getName() + " en " + branch.getName());
        }
        bp.setStock(newStock);
        branchProductRepo.save(bp);

        InventoryMovement movement = new InventoryMovement();
        movement.setBranch(branch);
        movement.setProduct(product);
        movement.setUser(user);
        movement.setType(type);
        movement.setQuantity(quantity);
        movement.setStockAfter(newStock);
        movement.setReason(reason);
        movement.setDate(LocalDateTime.now());
        return movementRepo.save(movement);
    }

    @Override
    @Transactional(readOnly = true)
    public PageResponse<MovementResponse> movements(Long branchId, Long productId, int page, int size) {
        Sort newestFirst = Sort.by(Sort.Order.desc("date"), Sort.Order.desc("inventoryMovementId"));
        return PageResponse.of(movementRepo.search(branchId, productId, Pages.of(page, size, newestFirst)),
                InventoryServiceImpl::toMovement);
    }

    private static StockResponse toStock(StockRow r) {
        int stock = r.stock() != null ? r.stock() : 0;
        int minimum = r.minimumStock() != null ? r.minimumStock() : 0;
        return new StockResponse(r.productId(), r.productName(), r.barcode(), r.categoryName(), stock, minimum,
                stock <= minimum);
    }

    private static MovementResponse toMovement(InventoryMovement m) {
        return new MovementResponse(m.getInventoryMovementId(), m.getDate(), m.getType(), m.getQuantity(),
                m.getStockAfter(), m.getReason(), m.getProduct().getProductId(), m.getProduct().getName(),
                m.getBranch().getBranchId(), m.getBranch().getName(), m.getUser().getUsername());
    }
}
