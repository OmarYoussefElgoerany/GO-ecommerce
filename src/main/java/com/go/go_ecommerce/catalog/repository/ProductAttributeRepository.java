package com.go.go_ecommerce.catalog.repository;

import com.go.go_ecommerce.catalog.entity.ProductAttribute;
import com.go.go_ecommerce.catalog.entity.ProductAttributeId;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface ProductAttributeRepository extends JpaRepository<ProductAttribute, ProductAttributeId> {

    @Query("""
            SELECT pa FROM ProductAttribute pa JOIN FETCH pa.attribute a
            WHERE pa.product.id = :productId
            ORDER BY pa.position, a.position, a.id
            """)
    List<ProductAttribute> findAllWithAttributeByProductId(@Param("productId") Long productId);

    boolean existsByAttributeId(Long attributeId);
}
