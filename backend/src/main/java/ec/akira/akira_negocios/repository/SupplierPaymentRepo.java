package ec.akira.akira_negocios.repository;

import java.util.List;

import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import ec.akira.akira_negocios.model.entity.SupplierPayment;

@Repository
public interface SupplierPaymentRepo extends JpaRepository<SupplierPayment, Long> {

    @EntityGraph(attributePaths = { "user", "bankAccount", "bankAccount.bank", "cashSession" })
    List<SupplierPayment> findByPurchasePurchaseIdOrderByDateAscSupplierPaymentIdAsc(Long purchaseId);
}
