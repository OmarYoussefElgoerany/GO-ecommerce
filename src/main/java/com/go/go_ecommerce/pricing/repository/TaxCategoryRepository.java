package com.go.go_ecommerce.pricing.repository;

import com.go.go_ecommerce.pricing.entity.TaxCategory;
import org.springframework.data.jpa.repository.JpaRepository;

public interface TaxCategoryRepository extends JpaRepository<TaxCategory, Long> {}
