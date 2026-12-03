package elin.le.giftly.admin.dto;

import elin.le.giftly.common.enums.PaymentMethod;

import java.math.BigDecimal;

public record AdminRevenueByPaymentMethodResponse(
        PaymentMethod paymentMethod,
        BigDecimal revenue,
        long paymentCount,
        long paidOrderCount
) {}