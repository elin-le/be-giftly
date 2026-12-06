package elin.le.giftly.order.event;

import java.util.UUID;

public record OrderConfirmedEvent(UUID orderId) {
}