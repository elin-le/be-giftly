package elin.le.giftly.admin.dto;

import elin.le.giftly.order.dto.OrderResponse;

public record AdminGiftBoxRequestReviewResponse(
        AdminGiftBoxRequestResponse request,
        OrderResponse order
) {}