package elin.le.giftly.admin.service;

import elin.le.giftly.admin.dto.AdminAnalyticsSummaryResponse;
import elin.le.giftly.admin.dto.AdminDailyRevenueResponse;
import elin.le.giftly.admin.dto.AdminRevenueComparisonResponse;
import elin.le.giftly.admin.dto.AdminCustomerAnalyticsResponse;
import elin.le.giftly.admin.dto.AdminProductPerformanceResponse;
import elin.le.giftly.common.enums.ProductStatus;
import elin.le.giftly.exception.model.BadRequestException;
import elin.le.giftly.order.repository.OrderItemRepository;
import elin.le.giftly.order.repository.OrderRepository;
import elin.le.giftly.payment.repository.PaymentRepository;
import elin.le.giftly.product.entity.Category;
import elin.le.giftly.product.entity.Product;
import elin.le.giftly.product.repository.ProductRepository;
import elin.le.giftly.product.repository.ProductViewEventRepository;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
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

    private PaymentRepository.PaidOrderCustomerProjection customerOrder(
            UUID customerId, UUID orderId, LocalDate paidDate, String total) {
        PaymentRepository.PaidOrderCustomerProjection projection = mock(PaymentRepository.PaidOrderCustomerProjection.class);
        when(projection.getUserId()).thenReturn(customerId);
        when(projection.getOrderId()).thenReturn(orderId);
        when(projection.getPaidAt()).thenReturn(paidDate.atStartOfDay());
        when(projection.getOrderTotal()).thenReturn(new BigDecimal(total));
        return projection;
    }
}