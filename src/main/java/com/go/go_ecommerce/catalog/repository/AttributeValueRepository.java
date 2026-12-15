package com.go.go_ecommerce.catalog.repository;

import com.go.go_ecommerce.catalog.entity.AttributeValue;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface AttributeValueRepository extends JpaRepository<AttributeValue, Long> {

    boolean existsByAttributeId(Long attributeId);

    boolean existsByAttributeIdAndCode(Long attributeId, String code);

    List<AttributeValue> findAllByAttributeIdOrderByPositionAscIdAsc(Long attributeId);

    Optional<AttributeValue> findByIdAndAttributeId(Long id, Long attributeId);

    @Query("SELECT av FROM AttributeValue av JOIN FETCH av.attribute WHERE av.id IN :ids")
    List<AttributeValue> findAllWithAttributeByIdIn(@Param("ids") Collection<Long> ids);
}
