package elin.le.giftly.order.service;

import elin.le.giftly.cart.repository.CartItemRepository;
import elin.le.giftly.cart.repository.CartRepository;
import elin.le.giftly.exception.model.BadRequestException;
import elin.le.giftly.giftbox.service.GiftBoxPurchaseValidator;
import elin.le.giftly.order.repository.OrderItemRepository;
import elin.le.giftly.order.repository.OrderRepository;
import elin.le.giftly.product.repository.ProductVariantPolicyRepository;
import elin.le.giftly.product.repository.ProductVariantRepository;
import elin.le.giftly.user.entity.User;
import elin.le.giftly.user.repository.AddressRepository;
import elin.le.giftly.user.repository.UserRepository;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Pageable;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class OrderServiceOrderFilterTest {

    @Mock
    private OrderRepository orderRepository;
    @Mock
    private OrderItemRepository orderItemRepository;
    @Mock
    private CartRepository cartRepository;
    @Mock
    private CartItemRepository cartItemRepository;
    @Mock
    private ProductVariantRepository productVariantRepository;
    @Mock
    private ProductVariantPolicyRepository productVariantPolicyRepository;
    @Mock
    private GiftBoxPurchaseValidator giftBoxPurchaseValidator;
    @Mock
    private UserRepository userRepository;
    @Mock
    private AddressRepository addressRepository;
    @InjectMocks
    private OrderService orderService;

    @AfterEach
    void clearSecurityContext() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void convertsInclusiveDateRangeAndPassesCombinedFiltersToRepository() {
        UUID userId = UUID.randomUUID();
        String email = "customer@example.test";
        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken(email, "password"));
        when(userRepository.findByEmail(email)).thenReturn(Optional.of(
                User.builder().id(userId).email(email).build()));
        when(orderRepository.findMyOrders(
                any(), any(), any(), any(), any(), any(), any(), any(), any(Pageable.class)))
                .thenReturn(List.of());

        orderService.getMyOrders(
                "2026-11-25T10:15:30",
                2,
                "  GẤU BÔNG ",
                null,
                LocalDate.of(2026, 11, 1),
                LocalDate.of(2026, 11, 30),
                null,
                new BigDecimal("100000"),
                new BigDecimal("500000"));

        verify(orderRepository).findMyOrders(
                eq(userId),
                eq("%gấu bông%"),
                eq(LocalDateTime.of(2026, 11, 1, 0, 0)),
                eq(LocalDateTime.of(2026, 12, 1, 0, 0)),
                eq(null),
                eq(new BigDecimal("100000")),
                eq(new BigDecimal("500000")),
                eq(LocalDateTime.of(2026, 11, 25, 10, 15, 30)),
                any(Pageable.class));
    }

    @Test
    void rejectsConflictingDateAndAmountFilters() {
        assertThrows(BadRequestException.class, () -> orderService.getMyOrders(
                null,
                20,
                null,
                LocalDate.of(2026, 11, 28),
                LocalDate.of(2026, 11, 1),
                null,
                new BigDecimal("100"),
                null,
                null));
        assertThrows(BadRequestException.class, () -> orderService.getMyOrders(
                null,
                20,
                null,
                null,
                null,
                null,
                new BigDecimal("100"),
                new BigDecimal("50"),
                null));
    }

    @Test
    void mapsExactDateToAnInclusiveCalendarDay() {
        UUID userId = UUID.randomUUID();
        String email = "customer@example.test";
        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken(email, "password"));
        when(userRepository.findByEmail(email)).thenReturn(Optional.of(
                User.builder().id(userId).email(email).build()));
        when(orderRepository.findMyOrders(
                any(), any(), any(), any(), any(), any(), any(), any(), any(Pageable.class)))
                .thenReturn(List.of());

        orderService.getMyOrders(
                null,
                20,
                null,
                LocalDate.of(2026, 11, 28),
                null,
                null,
                null,
                null,
                null);

        verify(orderRepository).findMyOrders(
                eq(userId),
                eq("%"),
                eq(LocalDateTime.of(2026, 11, 28, 0, 0)),
                eq(LocalDateTime.of(2026, 11, 29, 0, 0)),
                eq(null),
                eq(null),
                eq(null),
                eq(null),
                any(Pageable.class));
    }
}