package com.go.go_ecommerce.catalog.repository;

import com.go.go_ecommerce.catalog.entity.ProductVariant;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface ProductVariantRepository extends JpaRepository<ProductVariant, Long> {

    List<ProductVariant> findAllByProductIdOrderByIdAsc(Long productId);

    List<ProductVariant> findAllByProductIdAndActiveTrueOrderByIdAsc(Long productId);

    Optional<ProductVariant> findByIdAndProductId(Long id, Long productId);

    boolean existsByProductIdAndActiveTrue(Long productId);

    boolean existsBySku(String sku);

    boolean existsBySkuAndIdNot(String sku, Long id);

    boolean existsByBarcode(String barcode);

    boolean existsByBarcodeAndIdNot(String barcode, Long id);

    @Query("""
            SELECT COUNT(v) > 0 FROM ProductVariant v
            WHERE v.product.id = :productId AND v.id <> :variantId AND v.optionSignature = :signature
            """)
    boolean existsOtherWithSignature(
            @Param("productId") Long productId,
            @Param("variantId") Long variantId,
            @Param("signature") String signature);
}
