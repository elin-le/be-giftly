package elin.le.giftly.admin.service;

import elin.le.giftly.admin.dto.AdminAnalyticsSummaryResponse;
import elin.le.giftly.admin.dto.AdminDailyRevenueResponse;
import elin.le.giftly.admin.dto.AdminRevenueComparisonResponse;
import elin.le.giftly.admin.dto.AdminCustomerAnalyticsResponse;
import elin.le.giftly.admin.dto.AdminProductPerformanceResponse;
import elin.le.giftly.admin.dto.AdminRfmCustomerResponse;
import elin.le.giftly.common.enums.PaymentMethod;
import elin.le.giftly.common.enums.ProductStatus;
import elin.le.giftly.exception.model.BadRequestException;
import elin.le.giftly.order.repository.OrderItemRepository;
import elin.le.giftly.order.repository.OrderRepository;
import elin.le.giftly.payment.repository.PaymentRepository;
import elin.le.giftly.product.entity.Category;
import elin.le.giftly.product.entity.Product;
import elin.le.giftly.product.entity.ProductVariant;
import elin.le.giftly.product.repository.ProductRepository;
import elin.le.giftly.product.repository.ProductViewEventRepository;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.math.RoundingMode;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.*;

class AdminAnalyticsServiceTest {

    private final PaymentRepository paymentRepository = mock(PaymentRepository.class);
    private final OrderRepository orderRepository = mock(OrderRepository.class);
    private final OrderItemRepository orderItemRepository = mock(OrderItemRepository.class);
    private final ProductRepository productRepository = mock(ProductRepository.class);
    private final ProductViewEventRepository productViewEventRepository = mock(ProductViewEventRepository.class);
    private final AdminAnalyticsService service = new AdminAnalyticsService(
            paymentRepository, orderRepository, orderItemRepository, productRepository, productViewEventRepository);

    @Test
    void calculatesRevenueAverageOrderValueAndCountsForInclusiveDateRange() {
        LocalDate from = LocalDate.of(2026, 11, 1);
        LocalDate to = LocalDate.of(2026, 11, 30);
        when(paymentRepository.sumPaidAmountBetween(from.atStartOfDay(), to.plusDays(1).atStartOfDay()))
                .thenReturn(new BigDecimal("300.00"));
        when(paymentRepository.countDistinctPaidOrdersBetween(from.atStartOfDay(), to.plusDays(1).atStartOfDay()))
                .thenReturn(2L);
        when(orderRepository.sumPaidOrderTotalsBetween(from.atStartOfDay(), to.plusDays(1).atStartOfDay()))
                .thenReturn(new BigDecimal("450.00"));
        when(orderRepository.countByOrderedAtGreaterThanEqualAndOrderedAtLessThan(
                from.atStartOfDay(), to.plusDays(1).atStartOfDay())).thenReturn(5L);
        when(orderRepository.countDistinctCustomersBetween(from.atStartOfDay(), to.plusDays(1).atStartOfDay()))
                .thenReturn(3L);

        AdminAnalyticsSummaryResponse result = service.getSummary(from, to);

        assertEquals(new BigDecimal("300.00"), result.totalRevenue());
        assertEquals(new BigDecimal("225.00"), result.averageOrderValue());
        assertEquals(2L, result.paidOrderCount());
        assertEquals(5L, result.totalOrderCount());
        assertEquals(3L, result.customerCount());
    }

    @Test
    void fillsMissingDaysInDailyRevenueSeriesWithZeros() {
        LocalDate from = LocalDate.of(2026, 11, 1);
        LocalDate middle = from.plusDays(1);
        LocalDate to = from.plusDays(2);
        PaymentRepository.DailyRevenueProjection projection = new PaymentRepository.DailyRevenueProjection() {
            @Override
            public LocalDate getRevenueDate() {
                return middle;
            }

            @Override
            public BigDecimal getRevenue() {
                return new BigDecimal("125.50");
            }

            @Override
            public long getPaymentCount() {
                return 1;
            }

            @Override
            public long getPaidOrderCount() {
                return 1;
            }
        };
        when(paymentRepository.findDailyPaidRevenue(from.atStartOfDay(), to.plusDays(1).atStartOfDay()))
                .thenReturn(List.of(projection));

        List<AdminDailyRevenueResponse> result = service.getDailyRevenue(from, to);

        assertEquals(3, result.size());
        assertEquals(BigDecimal.ZERO, result.get(0).revenue());
        assertEquals(new BigDecimal("125.50"), result.get(1).revenue());
        assertEquals(BigDecimal.ZERO, result.get(2).revenue());
        assertEquals(middle, result.get(1).date());
    }

    @Test
    void comparesDayRevenueAndSeparatesCashRevenueFromNetSales() {
        LocalDate today = LocalDate.now();
        LocalDate previousWeek = today.minusWeeks(1);
        LocalDateTime todayStart = today.atStartOfDay();
        LocalDateTime tomorrowStart = today.plusDays(1).atStartOfDay();
        LocalDateTime previousStart = previousWeek.atStartOfDay();
        LocalDateTime previousEnd = previousWeek.plusDays(1).atStartOfDay();
        when(paymentRepository.sumPaidAmountBetween(todayStart, tomorrowStart)).thenReturn(new BigDecimal("150.00"));
        when(paymentRepository.sumPaidAmountBetween(previousStart, previousEnd)).thenReturn(new BigDecimal("120.00"));
        when(paymentRepository.countDistinctPaidOrdersBetween(todayStart, tomorrowStart)).thenReturn(1L);
        when(orderRepository.sumPaidOrderTotalsBetween(todayStart, tomorrowStart)).thenReturn(new BigDecimal("160.00"));
        when(orderRepository.sumPaidOrderSubtotalsBetween(todayStart, tomorrowStart)).thenReturn(new BigDecimal("140.00"));

        AdminRevenueComparisonResponse result = service.getRevenueComparison("DAY");

        assertEquals(new BigDecimal("25.00"), result.revenueGrowthPercent());
        assertEquals(new BigDecimal("140.00"), result.netRevenue());
        assertEquals(new BigDecimal("140.00"), result.grossProfit());
        assertEquals(new BigDecimal("160.00"), result.averageOrderValue());
    }

    @Test
    void reportsReturningCustomerRetentionAndLifetimeMetrics() {
        LocalDate today = LocalDate.now();
        LocalDate from = today.minusDays(10);
        UUID returningCustomer = UUID.randomUUID();
        UUID newCustomer = UUID.randomUUID();
        List<PaymentRepository.PaidOrderCustomerProjection> history = List.of(
                customerOrder(returningCustomer, UUID.randomUUID(), today.minusDays(15), "100.00"),
                customerOrder(returningCustomer, UUID.randomUUID(), today.minusDays(2), "50.00"),
                customerOrder(newCustomer, UUID.randomUUID(), today.minusDays(1), "200.00"));
        when(paymentRepository.findPaidCustomerOrderHistory()).thenReturn(history);

        AdminCustomerAnalyticsResponse result = service.getCustomerAnalytics(from, today);

        assertEquals(1, result.newCustomers());
        assertEquals(1, result.returningCustomers());
        assertEquals(1, result.previousPeriodCustomers());
        assertEquals(1, result.retainedCustomers());
        assertEquals(new BigDecimal("100.00"), result.retentionRatePercent());
        assertEquals(new BigDecimal("175.00"), result.averageCustomerLifetimeValue());
        assertEquals(new BigDecimal("1.50"), result.averagePurchaseFrequency());
    }

    @Test
    void calculatesProductConversionRateFromUniqueVisitors() {
        UUID productId = UUID.randomUUID();
        Category category = mock(Category.class);
        Product product = mock(Product.class);
        when(product.getId()).thenReturn(productId);
        when(product.getName()).thenReturn("Gấu bông");
        when(product.getStatus()).thenReturn(ProductStatus.AVAILABLE);
        when(product.getCategory()).thenReturn(category);
        when(product.getVariants()).thenReturn(List.of());
        when(category.getId()).thenReturn(UUID.randomUUID());
        when(category.getName()).thenReturn("Thú bông");
        when(productRepository.findAll()).thenReturn(List.of(product));
        when(orderItemRepository.findPaidProductSales(any(), any())).thenReturn(List.of());
        when(productViewEventRepository.countDistinctVisitors(eq(productId), any(), any())).thenReturn(10L);
        when(productViewEventRepository.countDistinctConvertedVisitors(eq(productId), any(), any(), any(), any()))
                .thenReturn(2L);

        AdminProductPerformanceResponse result = service.getProductPerformance(
                LocalDate.now().minusDays(7), LocalDate.now(), "CONVERSION", 20);

        assertEquals(1, result.products().size());
        assertEquals(new BigDecimal("20.00"), result.products().getFirst().conversionRatePercent());
        assertEquals("UNDERPERFORMERS", result.products().getFirst().performanceSegment());
    }

    @Test
    void rejectsInvertedDateRangeBeforeQuerying() {
        assertThrows(BadRequestException.class,
                () -> service.getSummary(LocalDate.of(2026, 11, 2), LocalDate.of(2026, 11, 1)));
        verifyNoInteractions(paymentRepository, orderRepository);
    }

    @Test
    void defaultsNullSummaryAggregatesAndReturnsZeroAverageWhenThereAreNoPaidOrders() {
        LocalDate from = LocalDate.of(2026, 11, 1);
        LocalDate to = LocalDate.of(2026, 11, 2);
        when(paymentRepository.sumPaidAmountBetween(from.atStartOfDay(), to.plusDays(1).atStartOfDay()))
                .thenReturn(null);
        when(paymentRepository.countDistinctPaidOrdersBetween(from.atStartOfDay(), to.plusDays(1).atStartOfDay()))
                .thenReturn(0L);
        when(orderRepository.sumPaidOrderTotalsBetween(from.atStartOfDay(), to.plusDays(1).atStartOfDay()))
                .thenReturn(null);

        AdminAnalyticsSummaryResponse result = service.getSummary(from, to);

        assertEquals(BigDecimal.ZERO, result.totalRevenue());
        assertEquals(BigDecimal.ZERO, result.averageOrderValue());
    }

    @Test
    void calculatesCategoryTotalsAndReturnsEveryPaymentMethod() {
        LocalDate from = LocalDate.of(2026, 11, 1);
        LocalDate to = from.plusDays(1);
        UUID firstCategory = UUID.randomUUID();
        UUID secondCategory = UUID.randomUUID();
        List<OrderItemRepository.ProductSalesProjection> sales = List.of(
                salesRow(UUID.randomUUID(), firstCategory, "Gifts", 2, new BigDecimal("20.00"), 1,
                        0, new BigDecimal("5.00")),
                salesRow(UUID.randomUUID(), firstCategory, "Gifts", 3, null, 2,
                        0, BigDecimal.ZERO),
                salesRow(UUID.randomUUID(), secondCategory, "Cards", 1, new BigDecimal("7.00"), 1,
                        0, BigDecimal.ZERO));
        PaymentRepository.RevenueByPaymentMethodProjection cash = paymentMethodRow(
                PaymentMethod.COD, new BigDecimal("12.00"), 2, 1);
        when(orderItemRepository.findPaidProductSales(from.atStartOfDay(), to.plusDays(1).atStartOfDay()))
                .thenReturn(sales);
        when(paymentRepository.findPaidRevenueByPaymentMethodBetween(from.atStartOfDay(), to.plusDays(1).atStartOfDay()))
                .thenReturn(List.of(cash));

        var categories = service.getRevenueByCategory(from, to);
        var methods = service.getRevenueByPaymentMethod(from, to);

        assertEquals(2, categories.size());
        assertEquals(firstCategory, categories.getFirst().categoryId());
        assertEquals(new BigDecimal("20.00"), categories.getFirst().revenue());
        assertEquals(5L, categories.getFirst().unitsSold());
        assertEquals(PaymentMethod.COD, methods.getFirst().paymentMethod());
        assertEquals(new BigDecimal("12.00"), methods.getFirst().revenue());
        assertEquals(2, methods.size());
        assertEquals(PaymentMethod.ZALOPAY, methods.getLast().paymentMethod());
        assertEquals(BigDecimal.ZERO, methods.getLast().revenue());
    }

    @Test
    void handlesMissingCostsAndZeroPreviousRevenueInComparison() {
        OrderItemRepository.CostSummaryProjection products = costSummary(2L, 1L, new BigDecimal("5.00"));
        when(paymentRepository.sumPaidAmountBetween(any(), any())).thenReturn(BigDecimal.ZERO);
        when(paymentRepository.countDistinctPaidOrdersBetween(any(), any())).thenReturn(0L);
        when(orderRepository.sumPaidOrderTotalsBetween(any(), any())).thenReturn(null);
        when(orderRepository.sumPaidOrderSubtotalsBetween(any(), any())).thenReturn(null);
        when(orderItemRepository.findPaidProductCostSummary(any(), any())).thenReturn(products);
        when(orderItemRepository.findPaidComponentCostSummary(any(), any())).thenReturn(null);

        AdminRevenueComparisonResponse result = service.getRevenueComparison("MONTH");

        assertEquals(BigDecimal.ZERO, result.revenueGrowthPercent());
        assertEquals(new BigDecimal("50.00"), result.costCoveragePercent());
        assertNull(result.grossProfit());
        assertNull(result.grossProfitMarginPercent());
        assertEquals(BigDecimal.ZERO, result.averageOrderValue());
        assertThrows(BadRequestException.class, () -> service.getRevenueComparison("QUARTER"));
    }

    @Test
    void acceptsWeekMonthAndYearRevenueComparisonPeriodsAndUsesMonthByDefault() {
        when(paymentRepository.sumPaidAmountBetween(any(), any())).thenReturn(BigDecimal.ONE);
        when(paymentRepository.countDistinctPaidOrdersBetween(any(), any())).thenReturn(0L);
        when(orderRepository.sumPaidOrderTotalsBetween(any(), any())).thenReturn(null);
        when(orderRepository.sumPaidOrderSubtotalsBetween(any(), any())).thenReturn(null);
        when(orderItemRepository.findPaidProductCostSummary(any(), any())).thenReturn(null);
        when(orderItemRepository.findPaidComponentCostSummary(any(), any())).thenReturn(null);

        assertEquals("WEEK", service.getRevenueComparison("WEEK").period());
        assertEquals("MONTH", service.getRevenueComparison("MONTH").period());
        assertEquals("YEAR", service.getRevenueComparison("YEAR").period());
        assertEquals("MONTH", service.getRevenueComparison(null).period());
    }

    @Test
    void calculatesProductInventoryProfitSegmentsAndSortingMetrics() {
        LocalDate from = LocalDate.now().minusDays(7);
        LocalDate to = LocalDate.now();
        Category category = Category.builder().id(UUID.randomUUID()).name("Gifts").build();
        Product star = product("Star", ProductStatus.AVAILABLE, category, List.of(
                variant(2, new BigDecimal("5.00")), variant(3, null)));
        Product premium = product("Premium", ProductStatus.AVAILABLE, category,
                List.of(variant(1, null)));
        Product potential = product("Potential", ProductStatus.AVAILABLE, category,
                List.of(variant(null, new BigDecimal("4.00"))));
        Product underperformer = product("Underperformer", ProductStatus.AVAILABLE, category, List.of());
        Product discontinued = product("Discontinued", ProductStatus.DISCONTINUED, category, List.of());
        UUID starId = star.getId();
        UUID premiumId = premium.getId();
        UUID potentialId = potential.getId();
        List<OrderItemRepository.ProductSalesProjection> sales = List.of(
                salesRow(starId, category.getId(), category.getName(), 10, new BigDecimal("100.00"), 3,
                        0, new BigDecimal("40.00")),
                salesRow(premiumId, category.getId(), category.getName(), 1, new BigDecimal("80.00"), 1,
                        1, BigDecimal.ZERO),
                salesRow(potentialId, category.getId(), category.getName(), 8, new BigDecimal("10.00"), 2,
                        0, new BigDecimal("4.00")));
        when(productRepository.findAll()).thenReturn(List.of(star, premium, potential, underperformer, discontinued));
        when(orderItemRepository.findPaidProductSales(any(), any())).thenReturn(sales);
        when(productViewEventRepository.countDistinctVisitors(eq(premiumId), eq(from), eq(to))).thenReturn(10L);
        when(productViewEventRepository.countDistinctConvertedVisitors(eq(premiumId), eq(from), eq(to), any(), any()))
                .thenReturn(3L);
        when(productViewEventRepository.countDistinctVisitors(eq(potentialId), eq(from), eq(to))).thenReturn(2L);
        when(productViewEventRepository.countDistinctConvertedVisitors(eq(potentialId), eq(from), eq(to), any(), any()))
                .thenReturn(1L);

        AdminProductPerformanceResponse response = service.getProductPerformance(from, to, "REVENUE", 100);

        assertEquals(new BigDecimal("45.00"), response.revenueMedian());
        assertEquals(new BigDecimal("4.50"), response.unitsSoldMedian());
        assertEquals(new BigDecimal("10.00"), response.inventoryValue());
        assertEquals(new BigDecimal("33.33"), response.inventoryCostCoveragePercent());
        assertEquals(4, response.products().size());
        assertEquals("STARS", metric(response, "Star").performanceSegment());
        assertEquals("PREMIUM", metric(response, "Premium").performanceSegment());
        assertEquals("POTENTIAL", metric(response, "Potential").performanceSegment());
        assertEquals("UNDERPERFORMERS", metric(response, "Underperformer").performanceSegment());
        assertEquals(new BigDecimal("60.00"), metric(response, "Star").grossProfit());
        assertNull(metric(response, "Premium").grossProfit());
        assertEquals(new BigDecimal("30.00"), metric(response, "Premium").conversionRatePercent());
        assertEquals(new BigDecimal("50.00"), metric(response, "Potential").conversionRatePercent());
        assertNull(metric(response, "Star").conversionRatePercent());
        assertEquals("Underperformer", service.getProductPerformance(from, to, "LOW_PERFORMING", 10)
                .products().getFirst().productName());
        assertEquals("Star", service.getProductPerformance(from, to, "UNITS_SOLD", 10)
                .products().getFirst().productName());
        assertEquals("Potential", service.getProductPerformance(from, to, "CONVERSION", 10)
                .products().getFirst().productName());
        assertEquals("Star", service.getProductPerformance(from, to, null, 10).products().getFirst().productName());
    }

    @Test
    void rejectsInvalidProductPerformanceLimitsAndSortFields() {
        assertThrows(BadRequestException.class, () -> service.getProductPerformance(null, null, null, 0));
        assertThrows(BadRequestException.class, () -> service.getProductPerformance(null, null, null, 101));
        assertThrows(BadRequestException.class, () -> service.getProductPerformance(null, null, "POPULAR", 10));
    }

    @Test
    void reportsZeroMetricsForEmptyProductCatalog() {
        when(productRepository.findAll()).thenReturn(List.of());
        when(orderItemRepository.findPaidProductSales(any(), any())).thenReturn(List.of());

        AdminProductPerformanceResponse result = service.getProductPerformance(null, null, null, 10);

        assertEquals(BigDecimal.ZERO, result.revenueMedian());
        assertEquals(BigDecimal.ZERO, result.unitsSoldMedian());
        assertEquals(BigDecimal.ZERO, result.inventoryValue());
        assertEquals(new BigDecimal("100"), result.inventoryCostCoveragePercent());
        assertEquals(List.of(), result.products());
    }

    @Test
    void classifiesRfmSegmentsAndClampsFuturePurchasesToZeroRecency() {
        LocalDate today = LocalDate.now();
        UUID champions = UUID.randomUUID();
        UUID loyal = UUID.randomUUID();
        UUID atRisk = UUID.randomUUID();
        UUID lost = UUID.randomUUID();
        UUID potential = UUID.randomUUID();
        List<PaymentRepository.PaidOrderCustomerProjection> history = new java.util.ArrayList<>();
        addCustomerOrders(history, champions, today.minusDays(1), 5, 500);
        addCustomerOrders(history, loyal, today.minusDays(20), 4, 400);
        addCustomerOrders(history, atRisk, today.minusDays(100), 3, 300);
        addCustomerOrders(history, lost, today.minusDays(200), 1, 100);
        addCustomerOrders(history, potential, today.minusDays(3), 2, 200);
        when(paymentRepository.findPaidCustomerOrderHistory()).thenReturn(history);

        List<AdminRfmCustomerResponse> customers = service.getRfmCustomers(today, 10);

        assertEquals(5, customers.size());
        assertEquals("CHAMPIONS", rfmCustomer(customers, champions).segment());
        assertEquals("LOYAL_CUSTOMERS", rfmCustomer(customers, loyal).segment());
        assertEquals("AT_RISK", rfmCustomer(customers, atRisk).segment());
        assertEquals("LOST_CUSTOMERS", rfmCustomer(customers, lost).segment());
        assertEquals("POTENTIAL", rfmCustomer(customers, potential).segment());

        UUID futureCustomer = UUID.randomUUID();
        PaymentRepository.PaidOrderCustomerProjection futurePurchase = customerOrder(
                futureCustomer, UUID.randomUUID(), today.plusDays(2), "25.00");
        when(paymentRepository.findPaidCustomerOrderHistory()).thenReturn(List.of(futurePurchase));
        AdminRfmCustomerResponse future = service.getRfmCustomers(today, 1).getFirst();
        assertEquals(0L, future.recencyDays());
        assertEquals(3, future.recencyScore());
        assertThrows(BadRequestException.class, () -> service.getRfmCustomers(today, 0));
        assertThrows(BadRequestException.class, () -> service.getRfmCustomers(today, 501));
    }

    @Test
    void returnsEmptyCustomerAnalyticsWithoutRetentionHistory() {
        PaymentRepository.PaidOrderCustomerProjection unpaid = customerOrder(
                UUID.randomUUID(), UUID.randomUUID(), null, "10.00");
        when(paymentRepository.findPaidCustomerOrderHistory()).thenReturn(List.of(unpaid));

        AdminCustomerAnalyticsResponse result = service.getCustomerAnalytics(null, null);

        assertEquals(0L, result.newCustomers());
        assertEquals(0L, result.returningCustomers());
        assertNull(result.retentionRatePercent());
        assertEquals(BigDecimal.ZERO, result.averageCustomerLifetimeValue());
        assertEquals(BigDecimal.ZERO, result.averagePurchaseFrequency());
    }

    private PaymentRepository.PaidOrderCustomerProjection customerOrder(
            UUID customerId, UUID orderId, LocalDate paidDate, String total) {
        PaymentRepository.PaidOrderCustomerProjection projection = mock(PaymentRepository.PaidOrderCustomerProjection.class);
        when(projection.getUserId()).thenReturn(customerId);
        when(projection.getOrderId()).thenReturn(orderId);
        when(projection.getPaidAt()).thenReturn(paidDate == null ? null : paidDate.atStartOfDay());
        when(projection.getOrderTotal()).thenReturn(new BigDecimal(total));
        return projection;
    }

    private OrderItemRepository.ProductSalesProjection salesRow(UUID productId, UUID categoryId, String categoryName,
            long units, BigDecimal revenue, long paidOrders, long missingCosts, BigDecimal cost) {
        OrderItemRepository.ProductSalesProjection row = mock(OrderItemRepository.ProductSalesProjection.class);
        when(row.getProductId()).thenReturn(productId);
        when(row.getProductName()).thenReturn("Product " + productId);
        when(row.getCategoryId()).thenReturn(categoryId);
        when(row.getCategoryName()).thenReturn(categoryName);
        when(row.getUnitsSold()).thenReturn(units);
        when(row.getRevenue()).thenReturn(revenue);
        when(row.getPaidOrderCount()).thenReturn(paidOrders);
        when(row.getMissingCostUnits()).thenReturn(missingCosts);
        when(row.getCostOfGoodsSold()).thenReturn(cost);
        return row;
    }

    private PaymentRepository.RevenueByPaymentMethodProjection paymentMethodRow(
            PaymentMethod method, BigDecimal revenue, long count, long paidOrders) {
        PaymentRepository.RevenueByPaymentMethodProjection row = mock(
                PaymentRepository.RevenueByPaymentMethodProjection.class);
        when(row.getPaymentMethod()).thenReturn(method);
        when(row.getRevenue()).thenReturn(revenue);
        when(row.getPaymentCount()).thenReturn(count);
        when(row.getPaidOrderCount()).thenReturn(paidOrders);
        return row;
    }

    private OrderItemRepository.CostSummaryProjection costSummary(Long units, Long missing, BigDecimal cost) {
        OrderItemRepository.CostSummaryProjection projection = mock(OrderItemRepository.CostSummaryProjection.class);
        when(projection.getTotalUnits()).thenReturn(units);
        when(projection.getMissingCostUnits()).thenReturn(missing);
        when(projection.getCostOfGoodsSold()).thenReturn(cost);
        return projection;
    }

    private Product product(String name, ProductStatus status, Category category, List<ProductVariant> variants) {
        return Product.builder().id(UUID.randomUUID()).name(name).status(status).category(category)
                .variants(variants).build();
    }

    private ProductVariant variant(Integer stock, BigDecimal cost) {
        return ProductVariant.builder().stockQuantity(stock).costPrice(cost).build();
    }

    private AdminProductPerformanceResponse.ProductMetric metric(AdminProductPerformanceResponse response, String name) {
        return response.products().stream().filter(product -> product.productName().equals(name)).findFirst().orElseThrow();
    }

    private void addCustomerOrders(List<PaymentRepository.PaidOrderCustomerProjection> history, UUID customerId,
            LocalDate paidAt, int frequency, long total) {
        BigDecimal perOrder = BigDecimal.valueOf(total).divide(BigDecimal.valueOf(frequency), 2, RoundingMode.HALF_UP);
        for (int i = 0; i < frequency; i++) {
            history.add(customerOrder(customerId, UUID.randomUUID(), paidAt, perOrder.toPlainString()));
        }
    }

    private AdminRfmCustomerResponse rfmCustomer(List<AdminRfmCustomerResponse> customers, UUID customerId) {
        return customers.stream().filter(customer -> customer.customerId().equals(customerId)).findFirst().orElseThrow();
    }
}