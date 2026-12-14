package ec.akira.akira_negocios.repository;

import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import ec.akira.akira_negocios.model.entity.Person;

@Repository
public interface PersonRepo extends JpaRepository<Person, Long> {

    boolean existsByIdentification(String identification);

    Optional<Person> findByIdentification(String identification);
}
