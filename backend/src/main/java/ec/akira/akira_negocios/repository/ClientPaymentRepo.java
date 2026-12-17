package ec.akira.akira_negocios.repository;

import java.util.List;

import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import ec.akira.akira_negocios.model.entity.ClientPayment;

@Repository
public interface ClientPaymentRepo extends JpaRepository<ClientPayment, Long> {

    @EntityGraph(attributePaths = { "user", "bankAccount", "bankAccount.bank" })
    List<ClientPayment> findByClientDebtClientDebtIdOrderByDateAscClientPaymentIdAsc(Long clientDebtId);

    boolean existsByClientDebtClientDebtId(Long clientDebtId);

    /** Abonos cobrados en un turno, sumados por metodo: filas [PaymentMethodEnum, BigDecimal]. */
    @Query("""
            select p.paymentMethod, sum(p.amount) from ClientPayment p
            where p.cashSession.cashSessionId = :id
            group by p.paymentMethod
            """)
    List<Object[]> sumByMethod(@Param("id") Long cashSessionId);
}
