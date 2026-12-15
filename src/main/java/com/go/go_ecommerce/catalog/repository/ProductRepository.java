package com.go.go_ecommerce.catalog.repository;

import com.go.go_ecommerce.catalog.entity.Product;
import com.go.go_ecommerce.catalog.entity.ProductStatus;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface ProductRepository extends JpaRepository<Product, Long>, JpaSpecificationExecutor<Product> {

    boolean existsBySlug(String slug);

    boolean existsBySlugAndIdNot(String slug, Long id);

    @Query("SELECT p FROM Product p JOIN FETCH p.taxCategory WHERE p.id = :id")
    Optional<Product> findWithTaxCategoryById(@Param("id") Long id);

    @Query("""
            SELECT p FROM Product p JOIN FETCH p.taxCategory
            WHERE p.slug = :slug AND p.status = :status AND p.publishedAt IS NOT NULL
            """)
    Optional<Product> findPublishedBySlug(@Param("slug") String slug, @Param("status") ProductStatus status);
}
