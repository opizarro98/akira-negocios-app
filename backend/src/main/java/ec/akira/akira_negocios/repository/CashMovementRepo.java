package ec.akira.akira_negocios.repository;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import ec.akira.akira_negocios.model.entity.CashMovement;

@Repository
public interface CashMovementRepo extends JpaRepository<CashMovement, Long> {

    List<CashMovement> findByCashSessionCashSessionIdOrderByDateAscCashMovementIdAsc(Long cashSessionId);
}
