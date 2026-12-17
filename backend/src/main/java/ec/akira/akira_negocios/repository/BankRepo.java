package ec.akira.akira_negocios.repository;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import ec.akira.akira_negocios.model.entity.Bank;

@Repository
public interface BankRepo extends JpaRepository<Bank, Long> {

    List<Bank> findByActiveTrueOrderByNameAsc();
}
