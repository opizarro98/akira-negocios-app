package ec.akira.akira_negocios.repository;

import java.util.Optional;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import ec.akira.akira_negocios.model.entity.Client;

@Repository
public interface ClientRepo extends JpaRepository<Client, Long> {

    boolean existsByPersonPersonId(Long personId);

    Optional<Client> findByPersonIdentification(String identification);

    @Query(value = """
            select c from Client c join fetch c.person p
            where (:includeInactive = true or c.active = true)
              and (:q is null
                   or lower(p.identification) like lower(concat('%', cast(:q as string), '%'))
                   or lower(concat(p.firstName, ' ', p.lastName)) like lower(concat('%', cast(:q as string), '%'))
                   or lower(concat(p.lastName, ' ', p.firstName)) like lower(concat('%', cast(:q as string), '%')))
            """, countQuery = """
            select count(c) from Client c join c.person p
            where (:includeInactive = true or c.active = true)
              and (:q is null
                   or lower(p.identification) like lower(concat('%', cast(:q as string), '%'))
                   or lower(concat(p.firstName, ' ', p.lastName)) like lower(concat('%', cast(:q as string), '%'))
                   or lower(concat(p.lastName, ' ', p.firstName)) like lower(concat('%', cast(:q as string), '%')))
            """)
    Page<Client> search(@Param("q") String q, @Param("includeInactive") boolean includeInactive, Pageable pageable);
}
