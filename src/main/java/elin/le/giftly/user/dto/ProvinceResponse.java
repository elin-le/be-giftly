package elin.le.giftly.user.dto;

public record ProvinceResponse(
        String code,
        String name,
        String fullName,
        String type,
        Integer communeCount
) {}