package elin.le.giftly.product.dto;

import jakarta.validation.constraints.NotNull;

import java.util.UUID;

public record RecordProductViewRequest(
        @NotNull UUID visitorId
) {}