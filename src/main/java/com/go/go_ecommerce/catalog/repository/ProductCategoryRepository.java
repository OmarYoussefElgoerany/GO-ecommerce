package com.go.go_ecommerce.catalog.repository;

import com.go.go_ecommerce.catalog.entity.ProductCategory;
import com.go.go_ecommerce.catalog.entity.ProductCategoryId;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface ProductCategoryRepository extends JpaRepository<ProductCategory, ProductCategoryId> {

    @Query("""
            SELECT pc FROM ProductCategory pc JOIN FETCH pc.category c
            WHERE pc.product.id = :productId
            ORDER BY pc.position, c.id
            """)
    List<ProductCategory> findAllWithCategoryByProductId(@Param("productId") Long productId);

    @Query("""
            SELECT pc FROM ProductCategory pc JOIN FETCH pc.category c
            WHERE pc.product.id = :productId AND c.active = true
            ORDER BY pc.position, c.id
            """)
    List<ProductCategory> findAllActiveWithCategoryByProductId(@Param("productId") Long productId);

    @Query("""
            SELECT pc FROM ProductCategory pc JOIN FETCH pc.category c
            WHERE pc.product.id IN :productIds AND c.active = true
            ORDER BY pc.position, c.id
            """)
    List<ProductCategory> findAllActiveWithCategoryByProductIdIn(@Param("productIds") List<Long> productIds);

    @Modifying(flushAutomatically = true, clearAutomatically = false)
    @Query("DELETE FROM ProductCategory pc WHERE pc.product.id = :productId")
    void deleteAllByProductId(@Param("productId") Long productId);
}
