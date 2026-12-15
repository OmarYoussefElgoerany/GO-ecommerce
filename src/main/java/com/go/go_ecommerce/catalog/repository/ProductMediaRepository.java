package com.go.go_ecommerce.catalog.repository;

import com.go.go_ecommerce.catalog.entity.ProductMedia;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ProductMediaRepository extends JpaRepository<ProductMedia, Long> {

    List<ProductMedia> findAllByProductIdOrderByPositionAscIdAsc(Long productId);

    Optional<ProductMedia> findByIdAndProductId(Long id, Long productId);
}
