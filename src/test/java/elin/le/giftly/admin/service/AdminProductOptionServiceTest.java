package elin.le.giftly.admin.service;

import elin.le.giftly.admin.dto.CreateProductOptionRequest;
import elin.le.giftly.admin.dto.CreateProductOptionValueRequest;
import elin.le.giftly.admin.dto.UpdateProductOptionRequest;
import elin.le.giftly.exception.model.ResourceNotFoundException;
import elin.le.giftly.product.entity.Product;
import elin.le.giftly.product.entity.ProductOption;
import elin.le.giftly.product.entity.ProductOptionValue;
import elin.le.giftly.product.repository.ProductOptionRepository;
import elin.le.giftly.product.repository.ProductOptionValueRepository;
import elin.le.giftly.product.repository.ProductRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AdminProductOptionServiceTest {

    @Mock
    private ProductRepository productRepository;
    @Mock
    private ProductOptionRepository productOptionRepository;
    @Mock
    private ProductOptionValueRepository productOptionValueRepository;
    @InjectMocks
    private AdminProductOptionService service;

    @Test
    void createsOptionWithValuesAndAllowsEmptyValueList() {
        UUID productId = UUID.randomUUID();
        when(productRepository.findById(productId)).thenReturn(Optional.of(product(productId)));
        when(productOptionRepository.save(any(ProductOption.class))).thenAnswer(invocation -> invocation.getArgument(0));

        ProductOption created = service.createOption(productId, new CreateProductOptionRequest("Size", 3, List.of(
                new CreateProductOptionValueRequest("Large", "#fff", new BigDecimal("12.00")))));
        ProductOption empty = service.createOption(productId, new CreateProductOptionRequest("Color", null, List.of()));

        assertEquals("Size", created.getName());
        assertEquals(3, created.getDisplayOrder());
        assertEquals("Large", created.getValues().getFirst().getValue());
        assertEquals(0, empty.getValues().size());
    }

    @Test
    void rejectsCreatingOptionForUnknownProduct() {
        UUID productId = UUID.randomUUID();
        when(productRepository.findById(productId)).thenReturn(Optional.empty());

        assertThrows(ResourceNotFoundException.class,
                () -> service.createOption(productId, new CreateProductOptionRequest("Size", 1, null)));
    }

    @Test
    void replacesOptionValuesUpdatingRetainedValuesAndDeletingRemovedValues() {
        UUID productId = UUID.randomUUID();
        UUID optionId = UUID.randomUUID();
        ProductOptionValue retained = ProductOptionValue.builder().value("Small").colorHex("#000")
                .priceAdjustment(new BigDecimal("5.00")).build();
        ProductOptionValue removed = ProductOptionValue.builder().value("Medium").build();
        ProductOption option = option(productId, optionId, new ArrayList<>(List.of(retained, removed)));
        when(productOptionRepository.findById(optionId)).thenReturn(Optional.of(option));
        when(productOptionRepository.save(any(ProductOption.class))).thenAnswer(invocation -> invocation.getArgument(0));

        ProductOption updated = service.updateOption(productId, optionId, new UpdateProductOptionRequest("New size", 4,
                List.of(
                        new CreateProductOptionValueRequest("Small", "#fff", null),
                        new CreateProductOptionValueRequest("Large", "#f00", new BigDecimal("10.00")),
                        new CreateProductOptionValueRequest("Large", "#f00", new BigDecimal("10.00")))));

        assertEquals("New size", updated.getName());
        assertEquals(4, updated.getDisplayOrder());
        assertEquals(2, updated.getValues().size());
        assertEquals("#fff", retained.getColorHex());
        assertEquals(new BigDecimal("5.00"), retained.getPriceAdjustment());
        verify(productOptionValueRepository).delete(removed);
    }

    @Test
    void updatesOptionNameWithoutReplacingValuesWhenValuesAreAbsent() {
        UUID productId = UUID.randomUUID();
        UUID optionId = UUID.randomUUID();
        ProductOptionValue value = ProductOptionValue.builder().value("One").build();
        ProductOption option = option(productId, optionId, new ArrayList<>(List.of(value)));
        when(productOptionRepository.findById(optionId)).thenReturn(Optional.of(option));
        when(productOptionRepository.save(any(ProductOption.class))).thenAnswer(invocation -> invocation.getArgument(0));

        ProductOption updated = service.updateOption(productId, optionId,
                new UpdateProductOptionRequest("Updated", null, null));

        assertEquals("Updated", updated.getName());
        assertEquals(1, updated.getValues().size());
        assertEquals(1, updated.getDisplayOrder());
    }

    @Test
    void rejectsUpdatingMissingOrForeignOption() {
        UUID productId = UUID.randomUUID();
        UUID optionId = UUID.randomUUID();
        when(productOptionRepository.findById(optionId)).thenReturn(Optional.empty());
        assertThrows(ResourceNotFoundException.class, () -> service.updateOption(productId, optionId,
                new UpdateProductOptionRequest("Name", null, null)));

        when(productOptionRepository.findById(optionId)).thenReturn(Optional.of(option(UUID.randomUUID(), optionId,
                new ArrayList<>())));
        assertThrows(ResourceNotFoundException.class, () -> service.updateOption(productId, optionId,
                new UpdateProductOptionRequest("Name", null, null)));
    }

    @Test
    void addsValueButRejectsCaseInsensitiveDuplicateAndForeignOption() {
        UUID productId = UUID.randomUUID();
        UUID optionId = UUID.randomUUID();
        ProductOption option = option(productId, optionId,
                new ArrayList<>(List.of(ProductOptionValue.builder().value("Blue").build())));
        when(productOptionRepository.findById(optionId)).thenReturn(Optional.of(option));
        when(productOptionValueRepository.save(any(ProductOptionValue.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        ProductOptionValue added = service.addOptionValue(productId, optionId,
                new CreateProductOptionValueRequest("Red", "#f00", BigDecimal.ONE));

        assertEquals("Red", added.getValue());
        assertEquals(2, option.getValues().size());
        assertThrows(IllegalArgumentException.class, () -> service.addOptionValue(productId, optionId,
                new CreateProductOptionValueRequest("bLuE", null, null)));
        assertThrows(ResourceNotFoundException.class, () -> service.addOptionValue(UUID.randomUUID(), optionId,
                new CreateProductOptionValueRequest("Green", null, null)));
    }

    @Test
    void updatesOptionValueAndPreservesAdjustmentWhenNotSpecified() {
        UUID productId = UUID.randomUUID();
        UUID optionId = UUID.randomUUID();
        UUID valueId = UUID.randomUUID();
        ProductOptionValue value = ProductOptionValue.builder().id(valueId).value("Old")
                .priceAdjustment(new BigDecimal("7.00")).option(option(productId, optionId, new ArrayList<>())).build();
        when(productOptionValueRepository.findById(valueId)).thenReturn(Optional.of(value));
        when(productOptionValueRepository.save(value)).thenReturn(value);

        ProductOptionValue updated = service.updateOptionValue(productId, optionId, valueId,
                new CreateProductOptionValueRequest("New", "#abc", null));

        assertEquals("New", updated.getValue());
        assertEquals("#abc", updated.getColorHex());
        assertEquals(new BigDecimal("7.00"), updated.getPriceAdjustment());
        assertThrows(ResourceNotFoundException.class, () -> service.updateOptionValue(productId, UUID.randomUUID(),
                valueId, new CreateProductOptionValueRequest("New", null, null)));
        assertThrows(ResourceNotFoundException.class, () -> service.updateOptionValue(UUID.randomUUID(), optionId,
                valueId, new CreateProductOptionValueRequest("New", null, null)));
    }

    @Test
    void deletesOptionAndValueAndChecksOwnership() {
        UUID productId = UUID.randomUUID();
        UUID optionId = UUID.randomUUID();
        UUID valueId = UUID.randomUUID();
        ProductOptionValue value = ProductOptionValue.builder().id(valueId).value("Blue").build();
        ProductOption option = option(productId, optionId, new ArrayList<>(List.of(value)));
        value.setOption(option);
        when(productOptionRepository.findById(optionId)).thenReturn(Optional.of(option));
        when(productOptionValueRepository.findById(valueId)).thenReturn(Optional.of(value));

        service.deleteOptionValue(productId, optionId, valueId);
        assertEquals(0, option.getValues().size());
        service.deleteOption(productId, optionId);
        verify(productOptionRepository).delete(option);
        verify(productOptionValueRepository).delete(value);

        assertThrows(ResourceNotFoundException.class, () -> service.deleteOption(UUID.randomUUID(), optionId));
        assertThrows(ResourceNotFoundException.class, () -> service.deleteOptionValue(productId, UUID.randomUUID(), valueId));
        assertThrows(ResourceNotFoundException.class, () -> service.deleteOptionValue(UUID.randomUUID(), optionId, valueId));
    }

    private Product product(UUID productId) {
        return Product.builder().id(productId).build();
    }

    private ProductOption option(UUID productId, UUID optionId, List<ProductOptionValue> values) {
        return ProductOption.builder().id(optionId).product(product(productId)).name("Size")
                .displayOrder(1).values(values).build();
    }
}