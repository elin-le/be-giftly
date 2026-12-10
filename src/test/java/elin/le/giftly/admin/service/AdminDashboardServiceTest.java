package elin.le.giftly.admin.service;

import elin.le.giftly.common.enums.OrderStatus;
import elin.le.giftly.order.repository.OrderRepository;
import elin.le.giftly.payment.repository.PaymentRepository;
import elin.le.giftly.product.repository.CategoryRepository;
import elin.le.giftly.product.repository.ProductRepository;
import elin.le.giftly.review.repository.ReviewRepository;
import elin.le.giftly.user.repository.UserRepository;
import org.junit.jupiter.api.Test;
import org.springframework.data.domain.PageImpl;

import java.math.BigDecimal;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class AdminDashboardServiceTest {

    private final ProductRepository productRepository = mock(ProductRepository.class);
    private final CategoryRepository categoryRepository = mock(CategoryRepository.class);
    private final OrderRepository orderRepository = mock(OrderRepository.class);
    private final UserRepository userRepository = mock(UserRepository.class);
    private final ReviewRepository reviewRepository = mock(ReviewRepository.class);
    private final PaymentRepository paymentRepository = mock(PaymentRepository.class);
    private final AdminDashboardService service = new AdminDashboardService(productRepository, categoryRepository,
            orderRepository, userRepository, reviewRepository, paymentRepository);

    @Test
    void usesZeroForNullAggregatesAndNoPaidOrders() {
        when(orderRepository.findByStatus(OrderStatus.PENDING_CONFIRMATION,
                org.springframework.data.domain.Pageable.unpaged())).thenReturn(new PageImpl<>(List.of()));
        when(paymentRepository.sumPaidAmount()).thenReturn(null);
        when(paymentRepository.countDistinctPaidOrders()).thenReturn(0L);
        when(orderRepository.sumPaidOrderTotals()).thenReturn(null);

        var result = service.getDashboardStats();

        assertEquals(BigDecimal.ZERO, result.totalRevenue());
        assertEquals(BigDecimal.ZERO, result.averageOrderValue());
        assertEquals(0L, result.paidOrderCount());
        assertEquals(0L, result.pendingOrders());
        assertEquals(0L, result.lowStockProducts());
    }

    @Test
    void calculatesAveragePaidOrderValueAndMapsCounts() {
        when(productRepository.count()).thenReturn(8L);
        when(categoryRepository.count()).thenReturn(3L);
        when(orderRepository.count()).thenReturn(10L);
        when(userRepository.count()).thenReturn(6L);
        when(reviewRepository.count()).thenReturn(4L);
        when(orderRepository.findByStatus(OrderStatus.PENDING_CONFIRMATION,
                org.springframework.data.domain.Pageable.unpaged())).thenReturn(new PageImpl<>(List.of()));
        when(paymentRepository.sumPaidAmount()).thenReturn(new BigDecimal("120.00"));
        when(paymentRepository.countDistinctPaidOrders()).thenReturn(3L);
        when(orderRepository.sumPaidOrderTotals()).thenReturn(new BigDecimal("150.00"));

        var result = service.getDashboardStats();

        assertEquals(8L, result.totalProducts());
        assertEquals(3L, result.totalCategories());
        assertEquals(10L, result.totalOrders());
        assertEquals(6L, result.totalUsers());
        assertEquals(4L, result.totalReviews());
        assertEquals(new BigDecimal("120.00"), result.totalRevenue());
        assertEquals(new BigDecimal("50.00"), result.averageOrderValue());
        assertEquals(3L, result.paidOrderCount());
    }
}