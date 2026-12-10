package elin.le.giftly.payment.service;

import elin.le.giftly.common.enums.PaymentMethod;
import elin.le.giftly.common.enums.PaymentStage;
import elin.le.giftly.common.enums.PaymentStatus;
import elin.le.giftly.exception.model.BadRequestException;
import elin.le.giftly.exception.model.ResourceNotFoundException;
import elin.le.giftly.order.entity.Order;
import elin.le.giftly.order.repository.OrderRepository;
import elin.le.giftly.payment.dto.CreatePaymentRequest;
import elin.le.giftly.payment.dto.PaymentResponse;
import elin.le.giftly.payment.entity.Payment;
import elin.le.giftly.payment.repository.PaymentRepository;
import elin.le.giftly.user.entity.User;
import elin.le.giftly.user.repository.UserRepository;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class PaymentServiceTest {

    private static final String EMAIL = "buyer@example.test";
    private final UUID userId = UUID.randomUUID();

    @Mock
    private PaymentRepository paymentRepository;
    @Mock
    private OrderRepository orderRepository;
    @Mock
    private UserRepository userRepository;
    @InjectMocks
    private PaymentService service;

    @BeforeEach
    void setUp() {
        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken(EMAIL, "password"));
        lenient().when(userRepository.findByEmail(EMAIL))
                .thenReturn(Optional.of(User.builder().id(userId).email(EMAIL).build()));
    }

    @AfterEach
    void clearSecurityContext() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void createsCodPaymentForOwnedOrder() {
        Order order = order(userId, null);
        when(orderRepository.findById(order.getId())).thenReturn(Optional.of(order));
        when(paymentRepository.findByOrderId(order.getId())).thenReturn(List.of());
        when(paymentRepository.save(any(Payment.class))).thenAnswer(invocation -> {
            Payment payment = invocation.getArgument(0);
            payment.setId(UUID.randomUUID());
            return payment;
        });

        PaymentResponse result = service.createPayment(new CreatePaymentRequest(order.getId(), PaymentMethod.COD));

        assertEquals(order.getId(), result.orderId());
        assertEquals(PaymentMethod.COD, result.paymentMethod());
        assertEquals(PaymentStatus.PENDING, result.paymentStatus());
        assertEquals(PaymentStage.FULL_PAYMENT, result.paymentStage());
        assertEquals(order.getTotalAmount(), result.amount());
        assertNull(result.checkoutUrl());
    }

    @Test
    void createsZaloPayCheckoutAndUsesRemainingStageAfterAdvancePayment() {
        Order order = order(userId, new BigDecimal("40.00"));
        Payment advancePayment = Payment.builder().paymentStage(PaymentStage.ADVANCE_PAYMENT)
                .paymentStatus(PaymentStatus.PAID).build();
        when(orderRepository.findById(order.getId())).thenReturn(Optional.of(order));
        when(paymentRepository.findByOrderId(order.getId())).thenReturn(List.of(advancePayment));
        when(paymentRepository.save(any(Payment.class))).thenAnswer(invocation -> {
            Payment payment = invocation.getArgument(0);
            payment.setId(UUID.randomUUID());
            return payment;
        });

        PaymentResponse result = service.createPayment(new CreatePaymentRequest(order.getId(), PaymentMethod.ZALOPAY));

        assertEquals(PaymentStage.REMAINING_PAYMENT, result.paymentStage());
        assertEquals(PaymentStatus.PENDING, result.paymentStatus());
        assertEquals(new BigDecimal("80.00"), result.amount());
        assertNotNull(result.checkoutUrl());
        verify(paymentRepository).save(any(Payment.class));
    }

    @Test
    void startsAdvanceStageWhenOrderRequiresAdvancePayment() {
        Order order = order(userId, new BigDecimal("40.00"));
        when(orderRepository.findById(order.getId())).thenReturn(Optional.of(order));
        when(paymentRepository.findByOrderId(order.getId())).thenReturn(List.of());
        when(paymentRepository.save(any(Payment.class))).thenAnswer(invocation -> invocation.getArgument(0));

        PaymentResponse result = service.createPayment(new CreatePaymentRequest(order.getId(), PaymentMethod.COD));

        assertEquals(PaymentStage.ADVANCE_PAYMENT, result.paymentStage());
        assertEquals(new BigDecimal("40.00"), result.amount());
    }

    @Test
    void rejectsPaymentForMissingOrAnotherCustomersOrder() {
        UUID orderId = UUID.randomUUID();
        when(orderRepository.findById(orderId)).thenReturn(Optional.empty());
        assertThrows(ResourceNotFoundException.class,
                () -> service.createPayment(new CreatePaymentRequest(orderId, PaymentMethod.COD)));

        Order otherCustomersOrder = order(UUID.randomUUID(), null);
        when(orderRepository.findById(otherCustomersOrder.getId())).thenReturn(Optional.of(otherCustomersOrder));
        assertThrows(BadRequestException.class,
                () -> service.createPayment(new CreatePaymentRequest(otherCustomersOrder.getId(), PaymentMethod.COD)));
    }

    @Test
    void rejectsCreatingPaymentForAlreadyPaidOrder() {
        Order order = order(userId, null);
        Payment paid = Payment.builder().paymentStatus(PaymentStatus.PAID).build();
        when(orderRepository.findById(order.getId())).thenReturn(Optional.of(order));
        when(paymentRepository.findByOrderId(order.getId())).thenReturn(List.of(paid));

        assertThrows(BadRequestException.class,
                () -> service.createPayment(new CreatePaymentRequest(order.getId(), PaymentMethod.COD)));
    }

    @Test
    void returnsOwnedPaymentsAndRejectsPaymentLookupForAnotherCustomer() {
        Order order = order(userId, null);
        Payment payment = Payment.builder().id(UUID.randomUUID()).order(order).paymentMethod(PaymentMethod.COD)
                .paymentStatus(PaymentStatus.PENDING).paymentStage(PaymentStage.FULL_PAYMENT)
                .amount(order.getTotalAmount()).build();
        when(orderRepository.findById(order.getId())).thenReturn(Optional.of(order));
        when(paymentRepository.findByOrderId(order.getId())).thenReturn(List.of(payment));
        when(paymentRepository.findById(payment.getId())).thenReturn(Optional.of(payment));

        List<PaymentResponse> payments = service.getPaymentsByOrder(order.getId());
        assertEquals(1, payments.size());
        assertEquals(payment.getId(), service.getPaymentById(payment.getId()).id());

        payment.setOrder(order(UUID.randomUUID(), null));
        assertThrows(BadRequestException.class, () -> service.getPaymentById(payment.getId()));
    }

    @Test
    void handlesSuccessfulAndFailedZaloPayCallbacks() {
        Order order = order(userId, null);
        Payment payment = Payment.builder().id(UUID.randomUUID()).order(order).paymentMethod(PaymentMethod.ZALOPAY)
                .paymentStatus(PaymentStatus.PENDING).paymentStage(PaymentStage.FULL_PAYMENT)
                .amount(order.getTotalAmount()).build();
        when(paymentRepository.findById(payment.getId())).thenReturn(Optional.of(payment));
        when(paymentRepository.save(any(Payment.class))).thenAnswer(invocation -> invocation.getArgument(0));

        PaymentResponse successful = service.handleZaloPayCallback(payment.getId(), true);
        assertEquals(PaymentStatus.PAID, successful.paymentStatus());
        assertNotNull(successful.paidAt());

        payment.setPaymentStatus(PaymentStatus.PENDING);
        PaymentResponse failed = service.handleZaloPayCallback(payment.getId(), false);
        assertEquals(PaymentStatus.FAILED, failed.paymentStatus());
    }

    @Test
    void rejectsCallbackForNonZaloPayPayment() {
        Payment payment = Payment.builder().id(UUID.randomUUID()).paymentMethod(PaymentMethod.COD).build();
        when(paymentRepository.findById(payment.getId())).thenReturn(Optional.of(payment));

        assertThrows(BadRequestException.class,
                () -> service.handleZaloPayCallback(payment.getId(), true));
    }

    private Order order(UUID ownerId, BigDecimal advanceAmount) {
        return Order.builder()
                .id(UUID.randomUUID())
                .userId(ownerId)
                .orderNumber("ORD-" + UUID.randomUUID())
                .totalAmount(new BigDecimal("120.00"))
                .requiredAdvanceAmount(advanceAmount)
                .build();
    }
}