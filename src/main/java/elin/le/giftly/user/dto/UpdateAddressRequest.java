package elin.le.giftly.user.dto;

import jakarta.validation.constraints.NotBlank;

public record UpdateAddressRequest(
        @NotBlank(message = "Recipient name is required")
        String recipientName,

        @NotBlank(message = "Phone is required")
        String phone,

        @NotBlank(message = "Address line is required")
        String addressLine,

        String ward,

        String district,

        String city,

        String provinceCode,

        String communeCode
) {
    public UpdateAddressRequest(
            String recipientName,
            String phone,
            String addressLine,
            String ward,
            String district,
            String city
    ) {
        this(recipientName, phone, addressLine, ward, district, city, null, null);
    }
}
