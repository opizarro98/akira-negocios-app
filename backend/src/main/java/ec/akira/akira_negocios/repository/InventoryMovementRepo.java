package ec.akira.akira_negocios.repository;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import ec.akira.akira_negocios.model.entity.InventoryMovement;

@Repository
public interface InventoryMovementRepo extends JpaRepository<InventoryMovement, Long> {

    @EntityGraph(attributePaths = { "product", "branch", "user" })
    @Query("""
            select m from InventoryMovement m
            where m.branch.branchId = :branchId
              and (:productId is null or m.product.productId = :productId)
            """)
    Page<InventoryMovement> search(@Param("branchId") Long branchId, @Param("productId") Long productId,
            Pageable pageable);
}
