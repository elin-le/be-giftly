package elin.le.giftly.product.service;

import elin.le.giftly.common.enums.ProductType;
import elin.le.giftly.exception.model.ResourceNotFoundException;
import elin.le.giftly.product.dto.ProductOptionResponse;
import elin.le.giftly.product.dto.ProductResponse;
import elin.le.giftly.product.entity.Product;
import elin.le.giftly.product.entity.ProductOption;
import elin.le.giftly.product.entity.ProductOptionValue;
import elin.le.giftly.product.entity.ProductVariant;
import elin.le.giftly.product.entity.ProductVariantOptionValue;
import elin.le.giftly.product.repository.ProductOptionRepository;
import elin.le.giftly.product.repository.ProductOptionValueRepository;
import elin.le.giftly.product.repository.ProductRepository;
import elin.le.giftly.product.repository.ProductVariantOptionValueRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ProductOptionServiceTest {

    @Mock
    private ProductOptionRepository productOptionRepository;
    @Mock
    private ProductRepository productRepository;
    @Mock
    private ProductVariantOptionValueRepository productVariantOptionValueRepository;
    @Mock
    private ProductOptionValueRepository productOptionValueRepository;
    @InjectMocks
    private ProductOptionService service;

    @Test
    void mapsProductOptionsAndTheirValues() {
        UUID productId = UUID.randomUUID();
        UUID optionId = UUID.randomUUID();
        UUID valueId = UUID.randomUUID();
        ProductOptionValue value = ProductOptionValue.builder().id(valueId).value("Large")
                .colorHex("#ffffff").priceAdjustment(new BigDecimal("20.00")).build();
        ProductOption option = ProductOption.builder().id(optionId).name("Size").displayOrder(2)
                .values(List.of(value)).build();
        when(productRepository.findById(productId)).thenReturn(Optional.of(Product.builder().id(productId).build()));
        when(productOptionRepository.findByProductId(productId)).thenReturn(List.of(option));

        List<ProductOptionResponse> result = service.getProductOptions(productId);

        assertEquals(1, result.size());
        assertEquals("Size", result.getFirst().name());
        assertEquals(2, result.getFirst().displayOrder());
        assertEquals("Large", result.getFirst().values().getFirst().value());
        assertEquals(new BigDecimal("20.00"), result.getFirst().values().getFirst().priceAdjustment());
    }

    @Test
    void rejectsOptionsForUnknownProduct() {
        UUID productId = UUID.randomUUID();
        when(productRepository.findById(productId)).thenReturn(Optional.empty());

        assertThrows(ResourceNotFoundException.class, () -> service.getProductOptions(productId));
    }

    @Test
    void resolvesVariantOnlyWhenItsOptionSetMatchesAndAddsPriceAdjustments() {
        UUID productId = UUID.randomUUID();
        UUID firstValueId = UUID.randomUUID();
        UUID secondValueId = UUID.randomUUID();
        ProductOption option = ProductOption.builder().name("Size").build();
        ProductOptionValue firstValue = ProductOptionValue.builder().id(firstValueId).option(option)
                .value("Large").colorHex("#ff0000").priceAdjustment(new BigDecimal("10.00")).build();
        ProductOptionValue secondValue = ProductOptionValue.builder().id(secondValueId).option(option)
                .value("Gift wrap").priceAdjustment(new BigDecimal("5.00")).build();
        ProductVariant variant = ProductVariant.builder().id(UUID.randomUUID()).sku("SKU-LARGE")
                .price(new BigDecimal("100.00")).stockQuantity(4)
                .optionValues(List.of(
                        ProductVariantOptionValue.builder().optionValue(firstValue).build(),
                        ProductVariantOptionValue.builder().optionValue(secondValue).build()))
                .build();
        Product product = Product.builder().id(productId).productType(ProductType.REGULAR)
                .variants(List.of(variant)).build();
        when(productRepository.findById(productId)).thenReturn(Optional.of(product));

        ProductResponse.VariantResponse result = service.resolveVariant(productId, List.of(firstValueId, secondValueId));

        assertEquals("SKU-LARGE", result.sku());
        assertEquals(new BigDecimal("100.00"), result.price());
        assertEquals(new BigDecimal("115.00"), result.finalPrice());
        assertEquals(4, result.stockQuantity());
        assertEquals(2, result.optionValues().size());
    }

    @Test
    void rejectsUnknownProductsVariantsAndNonMatchingOptionSets() {
        UUID productId = UUID.randomUUID();
        when(productRepository.findById(productId)).thenReturn(Optional.empty());
        assertThrows(ResourceNotFoundException.class, () -> service.resolveVariant(productId, List.of()));

        Product productWithoutVariants = Product.builder().id(productId).variants(List.of()).build();
        when(productRepository.findById(productId)).thenReturn(Optional.of(productWithoutVariants));
        assertThrows(ResourceNotFoundException.class, () -> service.resolveVariant(productId, List.of()));

        Product productWithVariant = Product.builder().id(productId)
                .variants(List.of(ProductVariant.builder().optionValues(List.of()).build())).build();
        when(productRepository.findById(productId)).thenReturn(Optional.of(productWithVariant));
        assertThrows(ResourceNotFoundException.class, () -> service.resolveVariant(productId, List.of(UUID.randomUUID())));
    }
}