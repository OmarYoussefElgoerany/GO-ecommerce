package com.go.go_ecommerce.catalog.variant;

import com.go.go_ecommerce.catalog.entity.AttributeValue;
import com.go.go_ecommerce.catalog.entity.ProductAttribute;
import com.go.go_ecommerce.catalog.entity.ProductVariant;
import com.go.go_ecommerce.catalog.entity.VariantAttributeValue;
import com.go.go_ecommerce.catalog.entity.VariantAttributeValueId;
import com.go.go_ecommerce.catalog.repository.AttributeValueRepository;
import com.go.go_ecommerce.catalog.repository.ProductAttributeRepository;
import com.go.go_ecommerce.catalog.repository.ProductVariantRepository;
import com.go.go_ecommerce.catalog.repository.VariantAttributeValueRepository;
import com.go.go_ecommerce.catalog.variant.dto.VariantAttributeSelectionRequest;
import com.go.go_ecommerce.catalog.variant.dto.VariantOptionResponse;
import com.go.go_ecommerce.catalog.variant.dto.VariantResponse;
import com.go.go_ecommerce.shared.exception.BadRequestException;
import com.go.go_ecommerce.shared.exception.BusinessRuleException;
import com.go.go_ecommerce.shared.exception.ConflictException;
import com.go.go_ecommerce.shared.exception.ResourceNotFoundException;
import jakarta.persistence.EntityManager;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class VariantOptionService {

    private final ProductVariantRepository productVariantRepository;
    private final ProductAttributeRepository productAttributeRepository;
    private final AttributeValueRepository attributeValueRepository;
    private final VariantAttributeValueRepository variantAttributeValueRepository;
    private final EntityManager entityManager;
    private final VariantMapper variantMapper;

    @Transactional(readOnly = true)
    public List<VariantOptionResponse> listOptions(Long productId, Long variantId) {
        findVariant(productId, variantId);
        return variantMapper.toOptionResponses(
                variantAttributeValueRepository.findAllWithValuesByVariantIdIn(List.of(variantId)));
    }

    @Transactional
    public VariantResponse replaceOptions(
            Long productId, Long variantId, List<VariantAttributeSelectionRequest> selections) {
        ProductVariant variant = findVariant(productId, variantId);

        Set<Long> seenAttributeIds = new HashSet<>();
        List<Long> valueIds = new ArrayList<>(selections.size());
        for (VariantAttributeSelectionRequest sel : selections) {
            if (!seenAttributeIds.add(sel.attributeId())) {
                throw new BadRequestException("attributes", "Duplicate attributeId: " + sel.attributeId());
            }
            valueIds.add(sel.attributeValueId());
        }

        Set<Long> declaredAxes = productAttributeRepository.findAllWithAttributeByProductId(productId).stream()
                .map(pa -> pa.getAttribute().getId())
                .collect(Collectors.toSet());

        Map<Long, AttributeValue> valuesById = valueIds.isEmpty()
                ? Map.of()
                : attributeValueRepository.findAllWithAttributeByIdIn(valueIds).stream()
                        .collect(Collectors.toMap(AttributeValue::getId, Function.identity()));

        List<AttributeValue> resolvedValues = new ArrayList<>(selections.size());
        for (VariantAttributeSelectionRequest sel : selections) {
            if (!declaredAxes.contains(sel.attributeId())) {
                throw new BusinessRuleException(
                        "Attribute " + sel.attributeId() + " is not declared on product " + productId);
            }
            AttributeValue av = valuesById.get(sel.attributeValueId());
            if (av == null || !av.getAttribute().getId().equals(sel.attributeId())) {
                throw new BusinessRuleException("Attribute value "
                        + sel.attributeValueId()
                        + " does not belong to attribute "
                        + sel.attributeId());
            }
            resolvedValues.add(av);
        }

        String candidateSignature = computeOptionSignature(resolvedValues);
        if (candidateSignature != null
                && productVariantRepository.existsOtherWithSignature(productId, variantId, candidateSignature)) {
            throw new ConflictException(
                    "Another variant of this product already uses option combination: " + candidateSignature);
        }

        List<VariantAttributeValue> existing =
                variantAttributeValueRepository.findAllWithValuesByVariantIdIn(List.of(variantId));
        if (!existing.isEmpty()) {
            variantAttributeValueRepository.deleteAllInBatch(existing);
            variantAttributeValueRepository.flush();
        }

        if (!resolvedValues.isEmpty()) {
            List<VariantAttributeValue> toInsert = resolvedValues.stream()
                    .map(av -> new VariantAttributeValue(variant, av))
                    .toList();
            variantAttributeValueRepository.saveAll(toInsert);
            variantAttributeValueRepository.flush();
        }

        enforceUniqueSignatureAndRefresh(variant);
        List<VariantAttributeValue> reloaded =
                variantAttributeValueRepository.findAllWithValuesByVariantIdIn(List.of(variantId));
        return variantMapper.toResponse(variant, reloaded);
    }

    @Transactional
    public VariantResponse removeOption(Long productId, Long variantId, Long attributeId) {
        ProductVariant variant = findVariant(productId, variantId);
        VariantAttributeValue vav = variantAttributeValueRepository
                .findById(new VariantAttributeValueId(variantId, attributeId))
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Variant attribute option", variantId + "/" + attributeId));
        variantAttributeValueRepository.delete(vav);
        variantAttributeValueRepository.flush();

        enforceUniqueSignatureAndRefresh(variant);
        List<VariantAttributeValue> reloaded =
                variantAttributeValueRepository.findAllWithValuesByVariantIdIn(List.of(variantId));
        return variantMapper.toResponse(variant, reloaded);
    }

    /**
     * Computes the canonical option signature matching {@code refresh_variant_option_signature()} in
     * {@code V3__catalog.sql} (sorted by attribute code, joined with {@code ;}), or {@code null} when empty.
     */
    static String computeOptionSignature(List<AttributeValue> values) {
        if (values == null || values.isEmpty()) {
            return null;
        }
        return values.stream()
                .sorted(Comparator.comparing(av -> av.getAttribute().getCode()))
                .map(av -> av.getAttribute().getCode() + "=" + av.getCode())
                .collect(Collectors.joining(";"));
    }

    private void enforceUniqueSignatureAndRefresh(ProductVariant variant) {
        // uq_variant_option_signature is DEFERRABLE INITIALLY DEFERRED; force check inside the transaction
        // so concurrent duplicates translate to 409 Conflict via DataIntegrityViolationException.
        entityManager
                .createNativeQuery("SET CONSTRAINTS uq_variant_option_signature IMMEDIATE")
                .executeUpdate();
        entityManager.refresh(variant);
    }

    private ProductVariant findVariant(Long productId, Long variantId) {
        return productVariantRepository
                .findByIdAndProductId(variantId, productId)
                .orElseThrow(() -> new ResourceNotFoundException("Product variant", variantId));
    }
}
