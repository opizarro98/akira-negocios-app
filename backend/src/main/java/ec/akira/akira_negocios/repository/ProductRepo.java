package ec.akira.akira_negocios.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import ec.akira.akira_negocios.model.entity.Product;

@Repository
public interface ProductRepo extends JpaRepository<Product, Long> {

    @EntityGraph(attributePaths = { "category", "supplier" })
    Optional<Product> findWithRelationsByProductId(Long productId);

    @EntityGraph(attributePaths = { "category", "supplier" })
    Optional<Product> findByBarcode(String barcode);

    boolean existsByBarcode(String barcode);

    boolean existsByBarcodeAndProductIdNot(String barcode, Long productId);

    /** Productos sin codigo de barras con ese nombre (para reconocerlos al importar). */
    List<Product> findByBarcodeIsNullAndNameIgnoreCase(String name);

    @EntityGraph(attributePaths = { "category", "supplier" })
    @Query("""
            select p from Product p
            where (:includeInactive = true or p.active = true)
              and (:categoryId is null or p.category.categoryId = :categoryId)
              and (:q is null
                   or lower(p.name) like lower(concat('%', cast(:q as string), '%'))
                   or p.barcode = :q)
            """)
    Page<Product> search(@Param("q") String q, @Param("categoryId") Long categoryId,
            @Param("includeInactive") boolean includeInactive, Pageable pageable);
}
