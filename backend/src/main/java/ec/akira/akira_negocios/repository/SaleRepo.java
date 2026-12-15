package ec.akira.akira_negocios.repository;

import java.time.LocalDateTime;
import java.util.Optional;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import ec.akira.akira_negocios.model.dto.sale.SaleSummary;
import ec.akira.akira_negocios.model.entity.Sale;

@Repository
public interface SaleRepo extends JpaRepository<Sale, Long> {

    @EntityGraph(attributePaths = { "branch", "client", "client.person", "user", "user.person" })
    Optional<Sale> findWithRelationsBySaleId(Long saleId);

    /** Ventas de una sucursal en [from, to), la mas reciente primero. */
    @Query(value = """
            select new ec.akira.akira_negocios.model.dto.sale.SaleSummary(
                s.saleId, s.date, s.status, concat(p.firstName, ' ', p.lastName), u.username, s.total)
            from Sale s
            join s.user u
            left join s.client c
            left join c.person p
            where s.branch.branchId = :branchId and s.date >= :from and s.date < :to
            order by s.date desc, s.saleId desc
            """, countQuery = """
            select count(s) from Sale s
            where s.branch.branchId = :branchId and s.date >= :from and s.date < :to
            """)
    Page<SaleSummary> search(@Param("branchId") Long branchId, @Param("from") LocalDateTime from,
            @Param("to") LocalDateTime to, Pageable pageable);
}
