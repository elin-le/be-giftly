package elin.le.giftly.user.dto;

import jakarta.validation.constraints.NotBlank;

public record CreateAddressRequest(
        @NotBlank(message = "Recipient name is required")
        String recipientName,

        @NotBlank(message = "Phone is required")
        String phone,

        @NotBlank(message = "Address line is required")
        String addressLine,

        String ward,

        String district,

        String city,

        Boolean isDefault,

        String provinceCode,

        String communeCode
) {
    public CreateAddressRequest(
            String recipientName,
            String phone,
            String addressLine,
            String ward,
            String district,
            String city,
            Boolean isDefault
    ) {
        this(recipientName, phone, addressLine, ward, district, city, isDefault, null, null);
    }
}
