package ec.akira.akira_negocios.repository;

import java.util.Optional;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import ec.akira.akira_negocios.model.dto.inventory.StockRow;
import ec.akira.akira_negocios.model.entity.BranchProduct;
import jakarta.persistence.LockModeType;

@Repository
public interface BranchProductRepo extends JpaRepository<BranchProduct, Long> {

    /** Bloquea la fila para que dos movimientos simultaneos no descuadren el stock. */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select bp from BranchProduct bp where bp.product.productId = :productId and bp.branch.branchId = :branchId")
    Optional<BranchProduct> findForUpdate(@Param("productId") Long productId, @Param("branchId") Long branchId);

    /**
     * Stock de todos los productos activos en una sucursal; los que nunca tuvieron
     * movimientos aparecen con stock 0.
     */
    @Query(value = """
            select new ec.akira.akira_negocios.model.dto.inventory.StockRow(
                p.productId, p.name, p.barcode, c.name, coalesce(bp.stock, 0), p.minimumStock)
            from Product p
            join p.category c
            left join BranchProduct bp on bp.product = p and bp.branch.branchId = :branchId
            where p.active = true
              and (:q is null
                   or lower(p.name) like lower(concat('%', cast(:q as string), '%'))
                   or p.barcode = :q)
              and (:lowOnly = false or coalesce(bp.stock, 0) <= p.minimumStock)
            order by p.name
            """, countQuery = """
            select count(p)
            from Product p
            left join BranchProduct bp on bp.product = p and bp.branch.branchId = :branchId
            where p.active = true
              and (:q is null
                   or lower(p.name) like lower(concat('%', cast(:q as string), '%'))
                   or p.barcode = :q)
              and (:lowOnly = false or coalesce(bp.stock, 0) <= p.minimumStock)
            """)
    Page<StockRow> findStock(@Param("branchId") Long branchId, @Param("q") String q,
            @Param("lowOnly") boolean lowOnly, Pageable pageable);
}
