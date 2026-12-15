package com.go.go_ecommerce.catalog.repository;

import com.go.go_ecommerce.catalog.entity.Attribute;
import org.springframework.data.jpa.repository.JpaRepository;

public interface AttributeRepository extends JpaRepository<Attribute, Long> {

    boolean existsByCode(String code);
}
