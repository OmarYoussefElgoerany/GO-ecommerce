package com.go.go_ecommerce.catalog.product;

import com.go.go_ecommerce.catalog.entity.Attribute;
import com.go.go_ecommerce.catalog.entity.Product;
import com.go.go_ecommerce.catalog.entity.ProductAttribute;
import com.go.go_ecommerce.catalog.entity.ProductAttributeId;
import com.go.go_ecommerce.catalog.product.dto.AttachProductAxisRequest;
import com.go.go_ecommerce.catalog.product.dto.ProductAxisResponse;
import com.go.go_ecommerce.catalog.product.dto.UpdateProductAxisRequest;
import com.go.go_ecommerce.catalog.repository.AttributeRepository;
import com.go.go_ecommerce.catalog.repository.ProductAttributeRepository;
import com.go.go_ecommerce.catalog.repository.ProductRepository;
import com.go.go_ecommerce.catalog.repository.VariantAttributeValueRepository;
import com.go.go_ecommerce.shared.exception.BusinessRuleException;
import com.go.go_ecommerce.shared.exception.ConflictException;
import com.go.go_ecommerce.shared.exception.ResourceNotFoundException;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class ProductAxisService {

    private final ProductRepository productRepository;
    private final AttributeRepository attributeRepository;
    private final ProductAttributeRepository productAttributeRepository;
    private final VariantAttributeValueRepository variantAttributeValueRepository;
    private final ProductMapper productMapper;

    @Transactional(readOnly = true)
    public List<ProductAxisResponse> listAxes(Long productId) {
        ensureProductExists(productId);
        return productMapper.toAxisResponses(productAttributeRepository.findAllWithAttributeByProductId(productId));
    }

    @Transactional
    public ProductAxisResponse attachAxis(Long productId, AttachProductAxisRequest request) {
        Product product = productRepository
                .findById(productId)
                .orElseThrow(() -> new ResourceNotFoundException("Product", productId));
        Attribute attribute = attributeRepository
                .findById(request.attributeId())
                .orElseThrow(() -> new BusinessRuleException("Attribute does not exist: " + request.attributeId()));

        ProductAttributeId id = new ProductAttributeId(productId, attribute.getId());
        if (productAttributeRepository.existsById(id)) {
            throw new ConflictException("Attribute is already attached to this product");
        }
        ProductAttribute pa = new ProductAttribute(product, attribute, request.position());
        pa = productAttributeRepository.saveAndFlush(pa);
        return productMapper.toAxisResponse(pa);
    }

    @Transactional
    public ProductAxisResponse updateAxisPosition(Long productId, Long attributeId, UpdateProductAxisRequest request) {
        ProductAttribute pa = productAttributeRepository
                .findById(new ProductAttributeId(productId, attributeId))
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Product attribute", productId + "/" + attributeId));
        pa.setPosition(request.position());
        pa = productAttributeRepository.saveAndFlush(pa);
        return productMapper.toAxisResponse(pa);
    }

    @Transactional
    public void detachAxis(Long productId, Long attributeId) {
        ProductAttributeId id = new ProductAttributeId(productId, attributeId);
        ProductAttribute pa = productAttributeRepository
                .findById(id)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Product attribute", productId + "/" + attributeId));
        if (variantAttributeValueRepository.existsByProductIdAndAttributeId(productId, attributeId)) {
            throw new ConflictException("Attribute axis is still referenced by one or more variants");
        }
        productAttributeRepository.delete(pa);
        productAttributeRepository.flush();
    }

    private void ensureProductExists(Long productId) {
        if (!productRepository.existsById(productId)) {
            throw new ResourceNotFoundException("Product", productId);
        }
    }
}
