package elin.le.giftly.admin.dto;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.UUID;

public record AdminRfmCustomerResponse(
        UUID customerId,
        LocalDateTime lastPurchaseAt,
        long recencyDays,
        long frequency,
        BigDecimal monetary,
        int recencyScore,
        int frequencyScore,
        int monetaryScore,
        String segment
) {}