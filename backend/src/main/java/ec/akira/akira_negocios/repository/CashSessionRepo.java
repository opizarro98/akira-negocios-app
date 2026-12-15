package ec.akira.akira_negocios.repository;

import java.time.LocalDateTime;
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

import ec.akira.akira_negocios.model.entity.CashSession;
import ec.akira.akira_negocios.model.enumEntity.StatusCashSessionEnum;
import jakarta.persistence.LockModeType;

@Repository
public interface CashSessionRepo extends JpaRepository<CashSession, Long> {

    @EntityGraph(attributePaths = { "branch", "user", "user.person" })
    Optional<CashSession> findFirstByUserUserIdAndStatus(Long userId, StatusCashSessionEnum status);

    @EntityGraph(attributePaths = { "branch", "user", "user.person" })
    Optional<CashSession> findWithRelationsByCashSessionId(Long cashSessionId);

    /**
     * Caja abierta del usuario, bloqueada hasta el fin de la transaccion: una venta, un
     * movimiento y el cierre de la misma caja no se cruzan.
     */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select s from CashSession s where s.user.userId = :userId and s.status = :status")
    Optional<CashSession> lockByUserAndStatus(@Param("userId") Long userId,
            @Param("status") StatusCashSessionEnum status);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select s from CashSession s where s.cashSessionId = :id")
    Optional<CashSession> lockById(@Param("id") Long id);

    /** Turnos abiertos en [from, to), los mas recientes primero. userId y branchId son opcionales. */
    @EntityGraph(attributePaths = { "branch", "user", "user.person" })
    @Query(value = """
            select s from CashSession s
            where (:branchId is null or s.branch.branchId = :branchId)
              and (:userId is null or s.user.userId = :userId)
              and s.openedAt >= :from and s.openedAt < :to
            order by s.openedAt desc, s.cashSessionId desc
            """, countQuery = """
            select count(s) from CashSession s
            where (:branchId is null or s.branch.branchId = :branchId)
              and (:userId is null or s.user.userId = :userId)
              and s.openedAt >= :from and s.openedAt < :to
            """)
    Page<CashSession> search(@Param("branchId") Long branchId, @Param("userId") Long userId,
            @Param("from") LocalDateTime from, @Param("to") LocalDateTime to, Pageable pageable);

    /** Pagos de las ventas de un turno, sumados por metodo: filas [PaymentMethodEnum, BigDecimal]. */
    @Query("""
            select p.paymentMethod, sum(p.amount) from SalePayment p
            where p.sale.cashSession.cashSessionId = :id
            group by p.paymentMethod
            """)
    List<Object[]> paymentsByMethod(@Param("id") Long cashSessionId);

    /** Numero de ventas y total vendido en un turno: una fila [Long, BigDecimal]. */
    @Query("select count(s), coalesce(sum(s.total), 0) from Sale s where s.cashSession.cashSessionId = :id")
    List<Object[]> salesTotals(@Param("id") Long cashSessionId);
}
