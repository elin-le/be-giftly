package elin.le.giftly.order.service;

import elin.le.giftly.common.enums.ReturnPolicy;
import elin.le.giftly.exception.model.BadRequestException;
import elin.le.giftly.product.entity.ProductVariantPolicy;
import elin.le.giftly.user.entity.Address;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class DeliveryFeeServiceTest {

    private final DeliveryFeeService deliveryFeeService = new DeliveryFeeService();

    @Test
    void chargesStandardFeeForRegularProducts() {
        BigDecimal fee = deliveryFeeService.calculateShippingFee(
                Address.builder().provinceCode("01").city("Hà Nội").build(), List.of());

        assertEquals(new BigDecimal("35000"), fee);
    }

    @Test
    void chargesSpecialHandlingFeeForBulkyProducts() {
        ProductVariantPolicy bulkyPolicy = ProductVariantPolicy.builder().isBulky(true).build();

        BigDecimal fee = deliveryFeeService.calculateShippingFee(
                Address.builder().provinceCode("01").city("Hà Nội").build(), List.of(bulkyPolicy));

        assertEquals(new BigDecimal("50000"), fee);
    }

    @Test
    void permitsPerishableProductsWithinHoChiMinhCityAndChargesSpecialHandlingFee() {
        ProductVariantPolicy perishablePolicy = ProductVariantPolicy.builder().isPerishable(true).build();

        BigDecimal fee = deliveryFeeService.calculateShippingFee(
                Address.builder().provinceCode("79").city("TP. Hồ Chí Minh").build(), List.of(perishablePolicy));

        assertEquals(new BigDecimal("50000"), fee);
    }

    @Test
    void rejectsPerishableProductsOutsideHoChiMinhCity() {
        ProductVariantPolicy perishablePolicy = ProductVariantPolicy.builder().isPerishable(true).build();

        assertThrows(BadRequestException.class, () -> deliveryFeeService.calculateShippingFee(
                Address.builder().provinceCode("01").city("Hà Nội").build(), List.of(perishablePolicy)));
    }

    @Test
    void recognizesLegacyHoChiMinhCityAddressesWithoutAdministrativeCodes() {
        ProductVariantPolicy nonReturnablePolicy = ProductVariantPolicy.builder()
                .returnPolicy(ReturnPolicy.NO_RETURN)
                .build();

        BigDecimal fee = deliveryFeeService.calculateShippingFee(
                Address.builder().city("Thành phố Hồ Chí Minh").build(), List.of(nonReturnablePolicy));

        assertEquals(new BigDecimal("50000"), fee);
    }
}