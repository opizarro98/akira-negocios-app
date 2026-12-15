package ec.akira.akira_negocios.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import ec.akira.akira_negocios.model.entity.Supplier;

@Repository
public interface SupplierRepo extends JpaRepository<Supplier, Long> {

    @EntityGraph(attributePaths = "person")
    List<Supplier> findAllByOrderByCompanyNameAsc();

    @EntityGraph(attributePaths = "person")
    List<Supplier> findByActiveTrueOrderByCompanyNameAsc();

    boolean existsByPersonPersonId(Long personId);

    List<Supplier> findByCompanyNameIgnoreCase(String companyName);

    Optional<Supplier> findFirstByPersonIdentification(String identification);
}
