package com.go.go_ecommerce.catalog.repository;

import com.go.go_ecommerce.catalog.entity.VariantAttributeValue;
import com.go.go_ecommerce.catalog.entity.VariantAttributeValueId;
import java.util.Collection;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface VariantAttributeValueRepository
        extends JpaRepository<VariantAttributeValue, VariantAttributeValueId> {

    @Query("""
            SELECT x FROM VariantAttributeValue x
            JOIN FETCH x.attribute a
            JOIN FETCH x.attributeValue av
            WHERE x.variant.id IN :variantIds
            ORDER BY a.position, a.code
            """)
    List<VariantAttributeValue> findAllWithValuesByVariantIdIn(@Param("variantIds") Collection<Long> variantIds);

    boolean existsByProductIdAndAttributeId(Long productId, Long attributeId);

    boolean existsByAttributeValueId(Long attributeValueId);
}
