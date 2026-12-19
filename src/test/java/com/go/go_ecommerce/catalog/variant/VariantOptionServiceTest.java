package com.go.go_ecommerce.catalog.variant;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.when;

import com.go.go_ecommerce.catalog.entity.Attribute;
import com.go.go_ecommerce.catalog.entity.AttributeValue;
import com.go.go_ecommerce.catalog.entity.Product;
import com.go.go_ecommerce.catalog.entity.ProductAttribute;
import com.go.go_ecommerce.catalog.entity.ProductVariant;
import com.go.go_ecommerce.catalog.repository.AttributeValueRepository;
import com.go.go_ecommerce.catalog.repository.ProductAttributeRepository;
import com.go.go_ecommerce.catalog.repository.ProductVariantRepository;
import com.go.go_ecommerce.catalog.repository.VariantAttributeValueRepository;
import com.go.go_ecommerce.catalog.variant.dto.VariantAttributeSelectionRequest;
import com.go.go_ecommerce.shared.exception.BusinessRuleException;
import com.go.go_ecommerce.shared.exception.ConflictException;
import jakarta.persistence.EntityManager;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mapstruct.factory.Mappers;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.Spy;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

@ExtendWith(MockitoExtension.class)
class VariantOptionServiceTest {

    @Mock
    private ProductVariantRepository productVariantRepository;

    @Mock
    private ProductAttributeRepository productAttributeRepository;

    @Mock
    private AttributeValueRepository attributeValueRepository;

    @Mock
    private VariantAttributeValueRepository variantAttributeValueRepository;

    @Mock
    private EntityManager entityManager;

    @Spy
    private VariantMapper variantMapper = Mappers.getMapper(VariantMapper.class);

    @InjectMocks
    private VariantOptionService variantOptionService;

    @Test
    void computesCanonicalSignatureSortedByAttributeCode() {
        Attribute size = new Attribute("size", "Size", null, 1);
        Attribute color = new Attribute("color", "Color", null, 0);
        AttributeValue m = new AttributeValue(size, "m", "M", null, 0);
        AttributeValue red = new AttributeValue(color, "red", "Red", null, 0);

        String sig = VariantOptionService.computeOptionSignature(List.of(m, red));
        assertThat(sig).isEqualTo("color=red;size=m");
        assertThat(VariantOptionService.computeOptionSignature(List.of())).isNull();
    }

    @Test
    void replaceOptionsRejectsUndeclaredProductAxis() {
        Product product = Product.builder().slug("p").title("P").build();
        ReflectionTestUtils.setField(product, "id", 1L);
        ProductVariant variant = ProductVariant.builder().product(product).sku("SKU-1").title("V").priceAmount(100L).build();
        ReflectionTestUtils.setField(variant, "id", 10L);

        when(productVariantRepository.findByIdAndProductId(10L, 1L)).thenReturn(Optional.of(variant));
        when(productAttributeRepository.findAllWithAttributeByProductId(1L)).thenReturn(List.of());
        when(attributeValueRepository.findAllWithAttributeByIdIn(List.of(99L))).thenReturn(List.of());

        assertThatThrownBy(() -> variantOptionService.replaceOptions(
                        1L, 10L, List.of(new VariantAttributeSelectionRequest(5L, 99L))))
                .isInstanceOf(BusinessRuleException.class)
                .hasMessageContaining("not declared");
    }

    @Test
    void replaceOptionsRejectsValueFromDifferentAttribute() {
        Product product = Product.builder().slug("p").title("P").build();
        ReflectionTestUtils.setField(product, "id", 1L);
        ProductVariant variant = ProductVariant.builder().product(product).sku("SKU-1").title("V").priceAmount(100L).build();
        ReflectionTestUtils.setField(variant, "id", 10L);

        Attribute color = new Attribute("color", "Color", null, 0);
        ReflectionTestUtils.setField(color, "id", 5L);
        Attribute size = new Attribute("size", "Size", null, 1);
        ReflectionTestUtils.setField(size, "id", 6L);
        AttributeValue sizeM = new AttributeValue(size, "m", "M", null, 0);
        ReflectionTestUtils.setField(sizeM, "id", 99L);

        when(productVariantRepository.findByIdAndProductId(10L, 1L)).thenReturn(Optional.of(variant));
        when(productAttributeRepository.findAllWithAttributeByProductId(1L))
                .thenReturn(List.of(new ProductAttribute(product, color, 0)));
        when(attributeValueRepository.findAllWithAttributeByIdIn(List.of(99L)))
                .thenReturn(List.of(sizeM));

        assertThatThrownBy(() -> variantOptionService.replaceOptions(
                        1L, 10L, List.of(new VariantAttributeSelectionRequest(5L, 99L))))
                .isInstanceOf(BusinessRuleException.class)
                .hasMessageContaining("does not belong");
    }

    @Test
    void replaceOptionsRejectsDuplicateSignatureAcrossVariants() {
        Product product = Product.builder().slug("p").title("P").build();
        ReflectionTestUtils.setField(product, "id", 1L);
        ProductVariant variant = ProductVariant.builder().product(product).sku("SKU-2").title("V2").priceAmount(100L).build();
        ReflectionTestUtils.setField(variant, "id", 11L);

        Attribute color = new Attribute("color", "Color", null, 0);
        ReflectionTestUtils.setField(color, "id", 5L);
        AttributeValue red = new AttributeValue(color, "red", "Red", null, 0);
        ReflectionTestUtils.setField(red, "id", 50L);

        when(productVariantRepository.findByIdAndProductId(11L, 1L)).thenReturn(Optional.of(variant));
        when(productAttributeRepository.findAllWithAttributeByProductId(1L))
                .thenReturn(List.of(new ProductAttribute(product, color, 0)));
        when(attributeValueRepository.findAllWithAttributeByIdIn(List.of(50L))).thenReturn(List.of(red));
        when(productVariantRepository.existsOtherWithSignature(1L, 11L, "color=red")).thenReturn(true);

        assertThatThrownBy(() -> variantOptionService.replaceOptions(
                        1L, 11L, List.of(new VariantAttributeSelectionRequest(5L, 50L))))
                .isInstanceOf(ConflictException.class)
                .hasMessageContaining("color=red");
    }
}
