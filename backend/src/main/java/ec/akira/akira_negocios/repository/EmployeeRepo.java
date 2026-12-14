package ec.akira.akira_negocios.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import ec.akira.akira_negocios.model.entity.Employee;

@Repository
public interface EmployeeRepo extends JpaRepository<Employee, Long> {

    @EntityGraph(attributePaths = "branch")
    Optional<Employee> findFirstByPersonPersonId(Long personId);

    @EntityGraph(attributePaths = { "person", "branch" })
    List<Employee> findAllByOrderByPersonLastNameAscPersonFirstNameAsc();

    boolean existsByPersonPersonId(Long personId);
}
