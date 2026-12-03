package elin.le.giftly.user.dto;

import java.util.UUID;

public record AddressResponse(
        UUID id,
        String recipientName,
        String phone,
        String addressLine,
        String ward,
        String district,
        String city,
        Boolean isDefault,
        String provinceCode,
        String provinceName,
        String communeCode,
        String communeName
) {
    public AddressResponse(
            UUID id,
            String recipientName,
            String phone,
            String addressLine,
            String ward,
            String district,
            String city,
            Boolean isDefault
    ) {
        this(id, recipientName, phone, addressLine, ward, district, city, isDefault,
                null, city, null, ward);
    }
}
