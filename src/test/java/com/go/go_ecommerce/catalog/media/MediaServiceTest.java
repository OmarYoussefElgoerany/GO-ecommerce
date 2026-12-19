package com.go.go_ecommerce.catalog.media;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.when;

import com.go.go_ecommerce.catalog.entity.Product;
import com.go.go_ecommerce.catalog.media.dto.MediaRequest;
import com.go.go_ecommerce.catalog.repository.ProductMediaRepository;
import com.go.go_ecommerce.catalog.repository.ProductRepository;
import com.go.go_ecommerce.catalog.repository.ProductVariantRepository;
import com.go.go_ecommerce.shared.exception.BusinessRuleException;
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
class MediaServiceTest {

    @Mock
    private ProductRepository productRepository;

    @Mock
    private ProductVariantRepository productVariantRepository;

    @Mock
    private ProductMediaRepository productMediaRepository;

    @Spy
    private MediaMapper mediaMapper = Mappers.getMapper(MediaMapper.class);

    @InjectMocks
    private MediaService mediaService;

    @Test
    void addMediaRejectsVariantBelongingToAnotherProduct() {
        Product product = Product.builder().slug("shirt").title("Shirt").build();
        ReflectionTestUtils.setField(product, "id", 1L);

        when(productRepository.findById(1L)).thenReturn(Optional.of(product));
        when(productVariantRepository.findByIdAndProductId(999L, 1L)).thenReturn(Optional.empty());

        MediaRequest request = new MediaRequest("https://cdn.example.eg/shirt.jpg", "Front", 0, 999L);

        assertThatThrownBy(() -> mediaService.addMedia(1L, request))
                .isInstanceOf(BusinessRuleException.class)
                .hasMessageContaining("does not belong");
    }
}
