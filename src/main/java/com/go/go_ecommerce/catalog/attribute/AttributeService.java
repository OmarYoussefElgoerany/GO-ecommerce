package com.go.go_ecommerce.catalog.attribute;

import com.go.go_ecommerce.catalog.CatalogConstraints;
import com.go.go_ecommerce.catalog.attribute.dto.AttributeResponse;
import com.go.go_ecommerce.catalog.attribute.dto.AttributeValueResponse;
import com.go.go_ecommerce.catalog.attribute.dto.CreateAttributeRequest;
import com.go.go_ecommerce.catalog.attribute.dto.CreateAttributeValueRequest;
import com.go.go_ecommerce.catalog.attribute.dto.UpdateAttributeRequest;
import com.go.go_ecommerce.catalog.attribute.dto.UpdateAttributeValueRequest;
import com.go.go_ecommerce.catalog.entity.Attribute;
import com.go.go_ecommerce.catalog.entity.AttributeValue;
import com.go.go_ecommerce.catalog.repository.AttributeRepository;
import com.go.go_ecommerce.catalog.repository.AttributeValueRepository;
import com.go.go_ecommerce.catalog.repository.ProductAttributeRepository;
import com.go.go_ecommerce.catalog.repository.VariantAttributeValueRepository;
import com.go.go_ecommerce.shared.dto.PageResponse;
import com.go.go_ecommerce.shared.exception.ConflictException;
import com.go.go_ecommerce.shared.exception.ResourceNotFoundException;
import java.util.List;
import java.util.Set;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class AttributeService {

    private static final Set<String> SORTABLE = Set.of("id", "code", "name", "position");

    private final AttributeRepository attributeRepository;
    private final AttributeValueRepository attributeValueRepository;
    private final ProductAttributeRepository productAttributeRepository;
    private final VariantAttributeValueRepository variantAttributeValueRepository;
    private final AttributeMapper attributeMapper;

    @Transactional(readOnly = true)
    public PageResponse<AttributeResponse> listAttributes(Pageable pageable) {
        Pageable validated = CatalogConstraints.validatePageable(pageable, SORTABLE);
        return PageResponse.from(attributeRepository.findAll(validated).map(attributeMapper::toResponse));
    }

    @Transactional(readOnly = true)
    public AttributeResponse getAttribute(Long attributeId) {
        return attributeMapper.toResponse(findAttribute(attributeId));
    }

    @Transactional
    public AttributeResponse createAttribute(CreateAttributeRequest request) {
        String code = request.code().trim();
        if (attributeRepository.existsByCode(code)) {
            throw new ConflictException("Attribute code already exists: " + code);
        }
        Attribute attribute = new Attribute(
                code, request.name().trim(), CatalogConstraints.trimToNull(request.nameAr()), request.position());
        return attributeMapper.toResponse(attributeRepository.saveAndFlush(attribute));
    }

    @Transactional
    public AttributeResponse updateAttribute(Long attributeId, UpdateAttributeRequest request) {
        Attribute attribute = findAttribute(attributeId);
        attribute.setName(request.name().trim());
        attribute.setNameAr(CatalogConstraints.trimToNull(request.nameAr()));
        attribute.setPosition(request.position() != null ? request.position() : 0);
        return attributeMapper.toResponse(attributeRepository.saveAndFlush(attribute));
    }

    @Transactional
    public void deleteAttribute(Long attributeId) {
        Attribute attribute = findAttribute(attributeId);
        if (attributeValueRepository.existsByAttributeId(attributeId)) {
            throw new ConflictException("Attribute still has values; delete them first");
        }
        if (productAttributeRepository.existsByAttributeId(attributeId)) {
            throw new ConflictException("Attribute is used as a product axis");
        }
        attributeRepository.delete(attribute);
        attributeRepository.flush();
    }

    @Transactional(readOnly = true)
    public List<AttributeValueResponse> listValues(Long attributeId) {
        findAttribute(attributeId);
        return attributeMapper.toValueResponses(
                attributeValueRepository.findAllByAttributeIdOrderByPositionAscIdAsc(attributeId));
    }

    @Transactional
    public AttributeValueResponse createValue(Long attributeId, CreateAttributeValueRequest request) {
        Attribute attribute = findAttribute(attributeId);
        String code = request.code().trim();
        if (attributeValueRepository.existsByAttributeIdAndCode(attributeId, code)) {
            throw new ConflictException("Attribute value code already exists for this attribute: " + code);
        }
        AttributeValue value = new AttributeValue(
                attribute,
                code,
                request.label().trim(),
                CatalogConstraints.trimToNull(request.labelAr()),
                request.position());
        return attributeMapper.toValueResponse(attributeValueRepository.saveAndFlush(value));
    }

    @Transactional
    public AttributeValueResponse updateValue(Long attributeId, Long valueId, UpdateAttributeValueRequest request) {
        AttributeValue value = findValue(attributeId, valueId);
        value.setLabel(request.label().trim());
        value.setLabelAr(CatalogConstraints.trimToNull(request.labelAr()));
        value.setPosition(request.position() != null ? request.position() : 0);
        return attributeMapper.toValueResponse(attributeValueRepository.saveAndFlush(value));
    }

    @Transactional
    public void deleteValue(Long attributeId, Long valueId) {
        AttributeValue value = findValue(attributeId, valueId);
        if (variantAttributeValueRepository.existsByAttributeValueId(valueId)) {
            throw new ConflictException("Attribute value is assigned to one or more variants");
        }
        attributeValueRepository.delete(value);
        attributeValueRepository.flush();
    }

    private Attribute findAttribute(Long attributeId) {
        return attributeRepository
                .findById(attributeId)
                .orElseThrow(() -> new ResourceNotFoundException("Attribute", attributeId));
    }

    private AttributeValue findValue(Long attributeId, Long valueId) {
        return attributeValueRepository
                .findByIdAndAttributeId(valueId, attributeId)
                .orElseThrow(() -> new ResourceNotFoundException("Attribute value", valueId));
    }
}
