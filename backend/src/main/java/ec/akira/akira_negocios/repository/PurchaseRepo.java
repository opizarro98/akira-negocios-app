package ec.akira.akira_negocios.repository;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import ec.akira.akira_negocios.model.entity.Purchase;
import jakarta.persistence.LockModeType;

@Repository
public interface PurchaseRepo extends JpaRepository<Purchase, Long> {

    boolean existsBySupplierSupplierIdAndInvoiceNumberIgnoreCase(Long supplierId, String invoiceNumber);

    @EntityGraph(attributePaths = { "supplier", "supplier.person", "branch", "user" })
    Optional<Purchase> findWithRelationsByPurchaseId(Long purchaseId);

    /** Compra bloqueada: dos pagos a la misma compra no se cruzan. */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select p from Purchase p where p.purchaseId = :id")
    Optional<Purchase> lockById(@Param("id") Long id);

    /**
     * Compras con fecha de factura en [from, to]. q es un patron "like" en minusculas sobre el
     * proveedor o el numero de factura ("%" para todas). El orden lo da el Pageable.
     */
    @EntityGraph(attributePaths = { "supplier", "supplier.person", "branch", "user" })
    @Query(value = """
            select p from Purchase p join p.supplier s join s.person sp
            where (:branchId is null or p.branch.branchId = :branchId)
              and (:supplierId is null or s.supplierId = :supplierId)
              and (:onlyPending = false
                   or p.status = ec.akira.akira_negocios.model.enumEntity.StatusPurchaseEnum.PENDIENTE)
              and p.invoiceDate >= :from and p.invoiceDate <= :to
              and (lower(s.companyName) like :q or sp.identification like :q
                   or lower(coalesce(p.invoiceNumber, '')) like :q)
            """, countQuery = """
            select count(p) from Purchase p join p.supplier s join s.person sp
            where (:branchId is null or p.branch.branchId = :branchId)
              and (:supplierId is null or s.supplierId = :supplierId)
              and (:onlyPending = false
                   or p.status = ec.akira.akira_negocios.model.enumEntity.StatusPurchaseEnum.PENDIENTE)
              and p.invoiceDate >= :from and p.invoiceDate <= :to
              and (lower(s.companyName) like :q or sp.identification like :q
                   or lower(coalesce(p.invoiceNumber, '')) like :q)
            """)
    Page<Purchase> search(@Param("branchId") Long branchId, @Param("supplierId") Long supplierId,
            @Param("onlyPending") boolean onlyPending, @Param("from") LocalDate from, @Param("to") LocalDate to,
            @Param("q") String q, Pageable pageable);

    /** Una fila [count, sum(pendiente), count(vencidas), sum(vencidas)] de las compras por pagar. */
    @Query("""
            select count(p), coalesce(sum(p.pendingAmount), 0),
                   coalesce(sum(case when p.dueDate < :today then 1 else 0 end), 0),
                   coalesce(sum(case when p.dueDate < :today then p.pendingAmount else 0 end), 0)
            from Purchase p
            where p.status = ec.akira.akira_negocios.model.enumEntity.StatusPurchaseEnum.PENDIENTE
              and (:branchId is null or p.branch.branchId = :branchId)
            """)
    List<Object[]> payable(@Param("branchId") Long branchId, @Param("today") LocalDate today);
}
