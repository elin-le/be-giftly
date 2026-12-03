package elin.le.giftly.admin.dto;

import java.math.BigDecimal;
import java.time.LocalDate;

public record AdminCustomerAnalyticsResponse(
        LocalDate from,
        LocalDate to,
        long newCustomers,
        long returningCustomers,
        long previousPeriodCustomers,
        long retainedCustomers,
        BigDecimal retentionRatePercent,
        BigDecimal averageCustomerLifetimeValue,
        BigDecimal averagePurchaseFrequency
) {}