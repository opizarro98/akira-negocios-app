package ec.akira.akira_negocios.repository;

import java.math.BigDecimal;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import ec.akira.akira_negocios.model.entity.ClientDebt;
import ec.akira.akira_negocios.model.enumEntity.StatusClientDebEnum;

@Repository
public interface ClientDebtRepo extends JpaRepository<ClientDebt, Long> {

    /** Saldo pendiente total del cliente (para validar su cupo de credito). */
    @Query("""
            select coalesce(sum(d.pendingAmount), 0) from ClientDebt d
            where d.client.clientId = :clientId and d.status = :status
            """)
    BigDecimal sumPending(@Param("clientId") Long clientId, @Param("status") StatusClientDebEnum status);

    Optional<ClientDebt> findFirstBySaleSaleId(Long saleId);
}
