package elin.le.giftly.order.service;

import elin.le.giftly.common.enums.ReturnPolicy;
import elin.le.giftly.exception.model.BadRequestException;
import elin.le.giftly.product.entity.ProductVariantPolicy;
import elin.le.giftly.user.entity.Address;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.text.Normalizer;
import java.util.List;
import java.util.Locale;

@Service
public class DeliveryFeeService {

    private static final String HO_CHI_MINH_PROVINCE_CODE = "79";
    private static final BigDecimal STANDARD_FEE = BigDecimal.valueOf(35000);
    private static final BigDecimal SPECIAL_HANDLING_FEE = BigDecimal.valueOf(50000);

    public BigDecimal calculateShippingFee(Address address, List<ProductVariantPolicy> policies) {
        boolean localDeliveryOnly = false;
        boolean specialHandling = false;
        for (ProductVariantPolicy policy : policies) {
            if (policy == null) {
                continue;
            }
            boolean perishable = Boolean.TRUE.equals(policy.getIsPerishable());
            boolean nonReturnable = policy.getReturnPolicy() == ReturnPolicy.NO_RETURN;
            boolean bulky = Boolean.TRUE.equals(policy.getIsBulky());
            localDeliveryOnly |= perishable || nonReturnable;
            specialHandling |= perishable || nonReturnable || bulky;
        }

        if (localDeliveryOnly && !isHoChiMinhAddress(address)) {
            throw new BadRequestException(
                    "Perishable or non-returnable products can only be delivered within Ho Chi Minh City");
        }
        return specialHandling ? SPECIAL_HANDLING_FEE : STANDARD_FEE;
    }

    private boolean isHoChiMinhAddress(Address address) {
        if (HO_CHI_MINH_PROVINCE_CODE.equals(address.getProvinceCode())) {
            return true;
        }
        if (address.getProvinceCode() != null) {
            return false;
        }
        String normalizedCity = normalize(address.getCity());
        return List.of("hochiminh", "hochiminhcity", "thanhphohochiminh", "tphochiminh", "tphcm", "hcm", "saigon")
                .contains(normalizedCity);
    }

    private String normalize(String value) {
        if (value == null) {
            return "";
        }
        String withoutDiacritics = Normalizer.normalize(value, Normalizer.Form.NFD)
                .replaceAll("\\p{M}", "");
        return withoutDiacritics.toLowerCase(Locale.ROOT)
                .replaceAll("[^a-z0-9]", "");
    }
}