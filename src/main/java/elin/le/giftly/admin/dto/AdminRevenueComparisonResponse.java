package elin.le.giftly.admin.dto;

import java.math.BigDecimal;
import java.time.LocalDate;

public record AdminRevenueComparisonResponse(
        String period,
        LocalDate currentFrom,
        LocalDate currentTo,
        LocalDate previousFrom,
        LocalDate previousTo,
        BigDecimal revenue,
        BigDecimal previousRevenue,
        BigDecimal revenueGrowthPercent,
        BigDecimal netRevenue,
        BigDecimal grossProfit,
        BigDecimal grossProfitMarginPercent,
        BigDecimal costCoveragePercent,
        BigDecimal averageOrderValue,
        long paidOrderCount
) {}