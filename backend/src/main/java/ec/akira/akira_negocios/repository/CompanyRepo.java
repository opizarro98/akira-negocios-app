package ec.akira.akira_negocios.repository;

import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import ec.akira.akira_negocios.model.entity.Company;

@Repository
public interface CompanyRepo extends JpaRepository<Company, Long> {

    /** El sistema maneja una sola empresa: la primera registrada. */
    Optional<Company> findFirstByOrderByCompanyIdAsc();
}
