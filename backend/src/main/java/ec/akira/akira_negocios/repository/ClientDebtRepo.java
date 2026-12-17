package ec.akira.akira_negocios.repository;

import java.math.BigDecimal;
import java.util.Optional;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import ec.akira.akira_negocios.model.entity.ClientDebt;
import ec.akira.akira_negocios.model.enumEntity.StatusClientDebEnum;
import jakarta.persistence.LockModeType;

@Repository
public interface ClientDebtRepo extends JpaRepository<ClientDebt, Long> {

    /** Saldo pendiente total del cliente (para validar su cupo de credito). */
    @Query("""
            select coalesce(sum(d.pendingAmount), 0) from ClientDebt d
            where d.client.clientId = :clientId and d.status = :status
            """)
    BigDecimal sumPending(@Param("clientId") Long clientId, @Param("status") StatusClientDebEnum status);

    Optional<ClientDebt> findFirstBySaleSaleId(Long saleId);

    /** Deuda bloqueada: dos abonos a la misma deuda no se cruzan. */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select d from ClientDebt d where d.clientDebtId = :id")
    Optional<ClientDebt> lockById(@Param("id") Long id);

    @EntityGraph(attributePaths = { "client", "client.person", "sale", "sale.branch" })
    Optional<ClientDebt> findWithRelationsByClientDebtId(Long id);

    /**
     * Deudas, las que vencen primero arriba. q es un patron "like" en minusculas sobre el
     * nombre o la identificacion del cliente ("%" para todas).
     */
    @EntityGraph(attributePaths = { "client", "client.person", "sale", "sale.branch" })
    @Query(value = """
            select d from ClientDebt d join d.client c join c.person p
            where (:clientId is null or c.clientId = :clientId)
              and (:onlyPending = false
                   or d.status = ec.akira.akira_negocios.model.enumEntity.StatusClientDebEnum.PENDIENTE)
              and (lower(concat(p.firstName, ' ', p.lastName)) like :q or p.identification like :q)
            order by d.dueDate asc, d.clientDebtId asc
            """, countQuery = """
            select count(d) from ClientDebt d join d.client c join c.person p
            where (:clientId is null or c.clientId = :clientId)
              and (:onlyPending = false
                   or d.status = ec.akira.akira_negocios.model.enumEntity.StatusClientDebEnum.PENDIENTE)
              and (lower(concat(p.firstName, ' ', p.lastName)) like :q or p.identification like :q)
            """)
    Page<ClientDebt> search(@Param("clientId") Long clientId, @Param("onlyPending") boolean onlyPending,
            @Param("q") String q, Pageable pageable);
}
