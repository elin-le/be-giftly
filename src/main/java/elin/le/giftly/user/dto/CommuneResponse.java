package elin.le.giftly.user.dto;

public record CommuneResponse(
        String code,
        String name,
        String type,
        String provinceCode,
        String provinceName,
        String postalCode
) {}