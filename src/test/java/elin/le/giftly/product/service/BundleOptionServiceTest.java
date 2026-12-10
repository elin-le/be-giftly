package elin.le.giftly.product.service;

import elin.le.giftly.common.enums.ComponentRole;
import elin.le.giftly.common.enums.GroupType;
import elin.le.giftly.common.enums.PricingMode;
import elin.le.giftly.common.enums.ReturnPolicy;
import elin.le.giftly.common.enums.SelectionType;
import elin.le.giftly.exception.model.ResourceNotFoundException;
import elin.le.giftly.product.dto.BundleComponentResponse;
import elin.le.giftly.product.dto.BundleOptionGroupResponse;
import elin.le.giftly.product.dto.GiftBoxVariantDetailResponse;
import elin.le.giftly.product.dto.ProductVariantPolicyResponse;
import elin.le.giftly.product.entity.BundleComponent;
import elin.le.giftly.product.entity.BundleOption;
import elin.le.giftly.product.entity.BundleOptionGroup;
import elin.le.giftly.product.entity.GiftBoxVariantDetail;
import elin.le.giftly.product.entity.ProductVariant;
import elin.le.giftly.product.entity.ProductVariantPolicy;
import elin.le.giftly.product.repository.BundleComponentRepository;
import elin.le.giftly.product.repository.BundleOptionGroupRepository;
import elin.le.giftly.product.repository.GiftBoxVariantDetailRepository;
import elin.le.giftly.product.repository.ProductVariantPolicyRepository;
import elin.le.giftly.product.repository.ProductVariantRepository;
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
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class BundleOptionServiceTest {

    @Mock
    private BundleOptionGroupRepository bundleOptionGroupRepository;
    @Mock
    private BundleComponentRepository bundleComponentRepository;
    @Mock
    private ProductVariantRepository productVariantRepository;
    @Mock
    private ProductVariantPolicyRepository productVariantPolicyRepository;
    @Mock
    private GiftBoxVariantDetailRepository giftBoxVariantDetailRepository;
    @InjectMocks
    private BundleOptionService service;

    @Test
    void mapsBundleOptionGroupsAndTheirOptions() {
        UUID variantId = UUID.randomUUID();
        BundleOption option = BundleOption.builder().id(UUID.randomUUID()).productVariantId(UUID.randomUUID())
                .pricingMode(PricingMode.FIXED_PRICE).fixedPrice(new BigDecimal("15.00")).build();
        BundleOptionGroup group = BundleOptionGroup.builder().id(UUID.randomUUID()).name("Greeting card")
                .groupType(GroupType.GREETING_CARD).selectionType(SelectionType.SINGLE)
                .minSelections(1).maxSelections(1).isRequired(true).displayOrder(1).options(List.of(option)).build();
        when(productVariantRepository.findById(variantId)).thenReturn(Optional.of(ProductVariant.builder().id(variantId).build()));
        when(bundleOptionGroupRepository.findByBundleVariantId(variantId)).thenReturn(List.of(group));

        List<BundleOptionGroupResponse> result = service.getBundleOptionGroups(variantId);

        assertEquals(1, result.size());
        assertEquals("Greeting card", result.getFirst().name());
        assertEquals(PricingMode.FIXED_PRICE, result.getFirst().options().getFirst().pricingMode());
        assertEquals(new BigDecimal("15.00"), result.getFirst().options().getFirst().fixedPrice());
    }

    @Test
    void mapsBundleComponentsAndRejectsUnknownVariant() {
        UUID variantId = UUID.randomUUID();
        BundleComponent component = BundleComponent.builder().id(UUID.randomUUID())
                .componentVariantId(UUID.randomUUID()).componentRole(ComponentRole.ACCESSORY)
                .quantity(2).isRequired(false).build();
        when(productVariantRepository.findById(variantId)).thenReturn(Optional.of(ProductVariant.builder().id(variantId).build()));
        when(bundleComponentRepository.findByBundleVariantId(variantId)).thenReturn(List.of(component));

        List<BundleComponentResponse> result = service.getBundleComponents(variantId);

        assertEquals(1, result.size());
        assertEquals(ComponentRole.ACCESSORY, result.getFirst().componentRole());
        assertEquals(2, result.getFirst().quantity());
        assertFalse(result.getFirst().isRequired());

        UUID missingVariantId = UUID.randomUUID();
        when(productVariantRepository.findById(missingVariantId)).thenReturn(Optional.empty());
        assertThrows(ResourceNotFoundException.class, () -> service.getBundleComponents(missingVariantId));
    }

    @Test
    void returnsDefaultPolicyWhenVariantHasNoPolicyAndMapsConfiguredPolicy() {
        UUID variantId = UUID.randomUUID();
        when(productVariantRepository.findById(variantId)).thenReturn(Optional.of(ProductVariant.builder().id(variantId).build()));
        when(productVariantPolicyRepository.findByVariantId(variantId)).thenReturn(null);

        ProductVariantPolicyResponse defaultPolicy = service.getProductVariantPolicy(variantId);

        assertEquals(variantId, defaultPolicy.variantId());
        assertFalse(defaultPolicy.isPerishable());
        assertFalse(defaultPolicy.isBulky());

        ProductVariantPolicy policy = ProductVariantPolicy.builder().id(UUID.randomUUID()).isPerishable(true)
                .isBulky(true).shelfLifeHours(24).returnPolicy(ReturnPolicy.NO_RETURN)
                .advancePaymentPercent(new BigDecimal("50.00")).build();
        when(productVariantPolicyRepository.findByVariantId(variantId)).thenReturn(policy);
        ProductVariantPolicyResponse configuredPolicy = service.getProductVariantPolicy(variantId);

        assertTrue(configuredPolicy.isPerishable());
        assertEquals(ReturnPolicy.NO_RETURN, configuredPolicy.returnPolicy());
        assertEquals(new BigDecimal("50.00"), configuredPolicy.advancePaymentPercent());
    }

    @Test
    void mapsGiftBoxDimensionsAndRejectsMissingDetails() {
        UUID variantId = UUID.randomUUID();
        ProductVariant variant = ProductVariant.builder().id(variantId).build();
        when(productVariantRepository.findById(variantId)).thenReturn(Optional.of(variant));
        GiftBoxVariantDetail detail = GiftBoxVariantDetail.builder().id(UUID.randomUUID())
                .innerLength(20.0).innerWidth(15.0).innerHeight(10.0)
                .maxWeight(new BigDecimal("2.50")).dimensionUnit("cm").weightUnit("kg").build();
        when(giftBoxVariantDetailRepository.findByVariantId(variantId)).thenReturn(detail);

        GiftBoxVariantDetailResponse result = service.getGiftBoxVariantDetail(variantId);

        assertEquals(variantId, result.variantId());
        assertEquals(20.0, result.innerLength());
        assertEquals(new BigDecimal("2.50"), result.maxWeight());
        assertEquals("cm", result.dimensionUnit());

        when(giftBoxVariantDetailRepository.findByVariantId(variantId)).thenReturn(null);
        assertThrows(ResourceNotFoundException.class, () -> service.getGiftBoxVariantDetail(variantId));
    }
}