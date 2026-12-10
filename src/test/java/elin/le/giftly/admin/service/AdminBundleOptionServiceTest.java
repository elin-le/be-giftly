package elin.le.giftly.admin.service;

import elin.le.giftly.admin.dto.CreateBundleComponentRequest;
import elin.le.giftly.admin.dto.CreateBundleOptionGroupRequest;
import elin.le.giftly.admin.dto.CreateBundleOptionRequest;
import elin.le.giftly.admin.dto.UpdateBundleComponentRequest;
import elin.le.giftly.admin.dto.UpdateBundleOptionGroupRequest;
import elin.le.giftly.common.enums.ComponentRole;
import elin.le.giftly.common.enums.GroupType;
import elin.le.giftly.common.enums.PricingMode;
import elin.le.giftly.common.enums.SelectionType;
import elin.le.giftly.exception.model.ResourceNotFoundException;
import elin.le.giftly.product.entity.BundleComponent;
import elin.le.giftly.product.entity.BundleOption;
import elin.le.giftly.product.entity.BundleOptionGroup;
import elin.le.giftly.product.entity.ProductVariant;
import elin.le.giftly.product.repository.BundleComponentRepository;
import elin.le.giftly.product.repository.BundleOptionGroupRepository;
import elin.le.giftly.product.repository.BundleOptionRepository;
import elin.le.giftly.product.repository.ProductVariantRepository;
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
class AdminBundleOptionServiceTest {

    @Mock
    private BundleOptionGroupRepository bundleOptionGroupRepository;
    @Mock
    private BundleOptionRepository bundleOptionRepository;
    @Mock
    private BundleComponentRepository bundleComponentRepository;
    @Mock
    private ProductVariantRepository productVariantRepository;
    @InjectMocks
    private AdminBundleOptionService service;

    @Test
    void createsOptionGroupWithOptionsAndSupportsEmptyOptions() {
        UUID variantId = UUID.randomUUID();
        when(productVariantRepository.findById(variantId)).thenReturn(Optional.of(ProductVariant.builder().id(variantId).build()));
        when(bundleOptionGroupRepository.save(any(BundleOptionGroup.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));
        CreateBundleOptionRequest option = new CreateBundleOptionRequest(UUID.randomUUID(), PricingMode.FIXED_PRICE,
                new BigDecimal("15.00"));

        var result = service.createBundleOptionGroup(new CreateBundleOptionGroupRequest(variantId, "Card",
                GroupType.GREETING_CARD, SelectionType.SINGLE, 1, 1, true, 2, List.of(option)));
        var empty = service.createBundleOptionGroup(new CreateBundleOptionGroupRequest(variantId, "Wrap",
                GroupType.PACKAGING_ACCESSORY, SelectionType.MULTIPLE, 0, 3, false, 3, List.of()));

        assertEquals("Card", result.name());
        assertEquals(option.productVariantId(), result.options().getFirst().productVariantId());
        assertEquals(new BigDecimal("15.00"), result.options().getFirst().fixedPrice());
        assertEquals(0, empty.options().size());
    }

    @Test
    void rejectsCreatingGroupForUnknownVariant() {
        UUID variantId = UUID.randomUUID();
        when(productVariantRepository.findById(variantId)).thenReturn(Optional.empty());

        assertThrows(ResourceNotFoundException.class, () -> service.createBundleOptionGroup(
                new CreateBundleOptionGroupRequest(variantId, "Card", GroupType.GREETING_CARD,
                        SelectionType.SINGLE, 1, 1, true, 1, null)));
    }

    @Test
    void updatesGroupAndReplacesOptionsOnlyWhenProvided() {
        UUID groupId = UUID.randomUUID();
        BundleOptionGroup group = group(groupId, new ArrayList<>(List.of(
                BundleOption.builder().productVariantId(UUID.randomUUID()).pricingMode(PricingMode.PRODUCT_PRICE).build())));
        when(bundleOptionGroupRepository.findById(groupId)).thenReturn(Optional.of(group));
        when(bundleOptionGroupRepository.save(any(BundleOptionGroup.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        var updated = service.updateBundleOptionGroup(groupId, new UpdateBundleOptionGroupRequest("Updated",
                GroupType.PACKAGING_ACCESSORY, SelectionType.MULTIPLE, 0, 2, false, 4,
                List.of(new CreateBundleOptionRequest(UUID.randomUUID(), PricingMode.FIXED_PRICE, BigDecimal.TEN))));
        assertEquals("Updated", updated.name());
        assertEquals(GroupType.PACKAGING_ACCESSORY, updated.groupType());
        assertEquals(1, updated.options().size());

        var unchangedOptions = service.updateBundleOptionGroup(groupId, new UpdateBundleOptionGroupRequest("Again",
                GroupType.PACKAGING_ACCESSORY, SelectionType.MULTIPLE, 0, 2, false, 4, null));
        assertEquals(1, unchangedOptions.options().size());
        assertThrows(ResourceNotFoundException.class, () -> service.updateBundleOptionGroup(UUID.randomUUID(),
                new UpdateBundleOptionGroupRequest("Missing", GroupType.PACKAGING_ACCESSORY, SelectionType.SINGLE,
                        1, 1, true, 1, null)));
    }

    @Test
    void deletesOptionGroupsAndOptionsAndReportsMissingRecords() {
        UUID groupId = UUID.randomUUID();
        UUID optionId = UUID.randomUUID();
        BundleOptionGroup group = group(groupId, new ArrayList<>());
        BundleOption option = BundleOption.builder().id(optionId).build();
        when(bundleOptionGroupRepository.findById(groupId)).thenReturn(Optional.of(group));
        when(bundleOptionRepository.findById(optionId)).thenReturn(Optional.of(option));

        service.deleteBundleOptionGroup(groupId);
        service.deleteBundleOption(optionId);

        verify(bundleOptionGroupRepository).delete(group);
        verify(bundleOptionRepository).delete(option);
        assertThrows(ResourceNotFoundException.class, () -> service.deleteBundleOptionGroup(UUID.randomUUID()));
        assertThrows(ResourceNotFoundException.class, () -> service.deleteBundleOption(UUID.randomUUID()));
    }

    @Test
    void createsUpdatesDeletesAndListsBundleComponents() {
        UUID bundleVariantId = UUID.randomUUID();
        UUID componentVariantId = UUID.randomUUID();
        UUID componentId = UUID.randomUUID();
        when(productVariantRepository.findById(bundleVariantId))
                .thenReturn(Optional.of(ProductVariant.builder().id(bundleVariantId).build()));
        when(productVariantRepository.findById(componentVariantId))
                .thenReturn(Optional.of(ProductVariant.builder().id(componentVariantId).build()));
        when(bundleComponentRepository.save(any(BundleComponent.class))).thenAnswer(invocation -> {
            BundleComponent saved = invocation.getArgument(0);
            if (saved.getId() == null) saved.setId(componentId);
            return saved;
        });
        BundleComponent component = BundleComponent.builder().id(componentId).bundleVariantId(bundleVariantId)
                .componentVariantId(componentVariantId).componentRole(ComponentRole.ACCESSORY)
                .quantity(1).isRequired(true).build();
        when(bundleComponentRepository.findById(componentId)).thenReturn(Optional.of(component));
        when(bundleComponentRepository.findAll()).thenReturn(List.of(component));
        when(bundleComponentRepository.findByBundleVariantId(bundleVariantId)).thenReturn(List.of(component));

        var created = service.createBundleComponent(new CreateBundleComponentRequest(bundleVariantId,
                componentVariantId, ComponentRole.ACCESSORY, 1, true));
        var updated = service.updateBundleComponent(componentId,
                new UpdateBundleComponentRequest(ComponentRole.PRODUCT, null, 2, null, null));

        assertEquals(componentId, created.id());
        assertEquals(ComponentRole.PRODUCT, updated.componentRole());
        assertEquals(2, updated.quantity());
        assertEquals(1, service.getAllBundleComponents().size());
        assertEquals(1, service.getBundleComponentsByVariantId(bundleVariantId).size());
        service.deleteBundleComponent(componentId);
        verify(bundleComponentRepository).delete(component);
        assertThrows(ResourceNotFoundException.class, () -> service.updateBundleComponent(UUID.randomUUID(),
                new UpdateBundleComponentRequest(null, null, null, null, null)));
        assertThrows(ResourceNotFoundException.class, () -> service.deleteBundleComponent(UUID.randomUUID()));
    }

    @Test
    void rejectsComponentCreationWhenEitherVariantIsMissing() {
        UUID bundleVariantId = UUID.randomUUID();
        UUID componentVariantId = UUID.randomUUID();
        when(productVariantRepository.findById(bundleVariantId)).thenReturn(Optional.empty());
        assertThrows(ResourceNotFoundException.class, () -> service.createBundleComponent(
                new CreateBundleComponentRequest(bundleVariantId, componentVariantId, ComponentRole.ACCESSORY, 1, true)));

        when(productVariantRepository.findById(bundleVariantId))
                .thenReturn(Optional.of(ProductVariant.builder().id(bundleVariantId).build()));
        when(productVariantRepository.findById(componentVariantId)).thenReturn(Optional.empty());
        assertThrows(ResourceNotFoundException.class, () -> service.createBundleComponent(
                new CreateBundleComponentRequest(bundleVariantId, componentVariantId, ComponentRole.ACCESSORY, 1, true)));
    }

    @Test
    void mapsOptionGroupListsFromBothRepositoryQueries() {
        UUID variantId = UUID.randomUUID();
        BundleOptionGroup group = group(UUID.randomUUID(), new ArrayList<>(List.of(
                BundleOption.builder().id(UUID.randomUUID()).productVariantId(variantId)
                        .pricingMode(PricingMode.PRODUCT_PRICE).build())));
        when(bundleOptionGroupRepository.findAll()).thenReturn(List.of(group));
        when(bundleOptionGroupRepository.findByBundleVariantId(variantId)).thenReturn(List.of(group));

        assertEquals(1, service.getAllBundleOptionGroups().getFirst().options().size());
        assertEquals(1, service.getBundleOptionGroupsByVariantId(variantId).size());
    }

    private BundleOptionGroup group(UUID groupId, List<BundleOption> options) {
        return BundleOptionGroup.builder().id(groupId).name("Card").groupType(GroupType.GREETING_CARD)
                .selectionType(SelectionType.SINGLE).minSelections(1).maxSelections(1)
                .isRequired(true).displayOrder(1).options(options).build();
    }
}