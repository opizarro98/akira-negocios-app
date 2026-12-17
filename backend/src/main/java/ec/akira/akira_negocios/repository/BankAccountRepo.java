package ec.akira.akira_negocios.repository;

import java.util.List;

import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import ec.akira.akira_negocios.model.entity.BankAccount;

@Repository
public interface BankAccountRepo extends JpaRepository<BankAccount, Long> {

    @EntityGraph(attributePaths = "bank")
    List<BankAccount> findAllByOrderByBankNameAscAccountNumberAsc();

    @EntityGraph(attributePaths = "bank")
    List<BankAccount> findByActiveTrueOrderByBankNameAscAccountNumberAsc();

    boolean existsByBankBankIdAndAccountNumber(Long bankId, String accountNumber);
}
