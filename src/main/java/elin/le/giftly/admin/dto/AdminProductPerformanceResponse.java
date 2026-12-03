package elin.le.giftly.admin.dto;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

public record AdminProductPerformanceResponse(
        LocalDate from,
        LocalDate to,
        BigDecimal revenueMedian,
        BigDecimal unitsSoldMedian,
        BigDecimal inventoryValue,
        BigDecimal inventoryCostCoveragePercent,
        List<ProductMetric> products
) {
    public record ProductMetric(
            UUID productId,
            String productName,
            UUID categoryId,
            String categoryName,
            long unitsSold,
            long paidOrderCount,
            BigDecimal revenue,
            BigDecimal grossProfit,
            BigDecimal conversionRatePercent,
            long uniqueVisitors,
            long convertedVisitors,
            int currentStock,
            BigDecimal inventoryValue,
            BigDecimal stockTurnoverRate,
            BigDecimal sellThroughRate,
            String performanceSegment,
            boolean inventoryMetricsEstimated
    ) {}
}