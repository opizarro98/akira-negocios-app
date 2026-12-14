package ec.akira.akira_negocios.repository;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import ec.akira.akira_negocios.model.entity.Branch;

@Repository
public interface BranchRepo extends JpaRepository<Branch, Long> {

    List<Branch> findAllByOrderByNameAsc();

    List<Branch> findByActiveTrueOrderByNameAsc();

    boolean existsByNameIgnoreCase(String name);

    boolean existsByNameIgnoreCaseAndBranchIdNot(String name, Long branchId);
}
