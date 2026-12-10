package elin.le.giftly.admin.service;

import elin.le.giftly.admin.dto.AdminPaymentResponse;
import elin.le.giftly.common.enums.PaymentMethod;
import elin.le.giftly.common.enums.PaymentStage;
import elin.le.giftly.common.enums.PaymentStatus;
import elin.le.giftly.exception.model.BadRequestException;
import elin.le.giftly.order.entity.Order;
import elin.le.giftly.order.repository.OrderRepository;
import elin.le.giftly.payment.entity.Payment;
import elin.le.giftly.payment.repository.PaymentRepository;
import elin.le.giftly.user.entity.User;
import elin.le.giftly.user.repository.UserRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AdminPaymentServiceTest {

    @Mock
    private PaymentRepository paymentRepository;
    @Mock
    private OrderRepository orderRepository;
    @Mock
    private UserRepository userRepository;
    @InjectMocks
    private AdminPaymentService service;

    @Test
    void returnsEmptyPageWhenFilteredOffsetExceedsAvailablePayments() {
        UUID orderId = UUID.randomUUID();
        Payment payment = Payment.builder().paymentStatus(PaymentStatus.PENDING).build();
        when(paymentRepository.findByOrderId(orderId)).thenReturn(List.of(payment));

        Page<?> result = service.getAllPayments(orderId, PaymentStatus.PENDING, PageRequest.of(2, 1));

        assertTrue(result.isEmpty());
        assertEquals(1, result.getTotalElements());
    }

    @Test
    void filtersByOrderAndStatusAndIncludesCustomerDetails() {
        UUID orderId = UUID.randomUUID();
        UUID userId = UUID.randomUUID();
        Order order = Order.builder().id(orderId).userId(userId).orderNumber("ORD-1").build();
        Payment matchingPayment = payment(order, PaymentStatus.PAID);
        Payment otherPayment = payment(order, PaymentStatus.FAILED);
        when(paymentRepository.findByOrderId(orderId)).thenReturn(List.of(matchingPayment, otherPayment));
        when(orderRepository.findById(orderId)).thenReturn(Optional.of(order));
        when(userRepository.findById(userId)).thenReturn(Optional.of(User.builder().id(userId)
                .email("customer@example.test").build()));

        Page<AdminPaymentResponse> result = service.getAllPayments(
                orderId, PaymentStatus.PAID, PageRequest.of(0, 10));

        assertEquals(1, result.getTotalElements());
        assertEquals("ORD-1", result.getContent().getFirst().orderNumber());
        assertEquals("customer@example.test", result.getContent().getFirst().userEmail());
        assertEquals(PaymentStatus.PAID, result.getContent().getFirst().paymentStatus());
    }

    @Test
    void recordsPaidAtWhenPaymentBecomesPaid() {
        UUID paymentId = UUID.randomUUID();
        Order order = Order.builder().id(UUID.randomUUID()).userId(UUID.randomUUID()).orderNumber("ORD-2").build();
        Payment payment = payment(order, PaymentStatus.PENDING);
        when(paymentRepository.findById(paymentId)).thenReturn(Optional.of(payment));
        when(paymentRepository.save(any(Payment.class))).thenAnswer(invocation -> invocation.getArgument(0));
        when(orderRepository.findById(order.getId())).thenReturn(Optional.of(order));
        when(userRepository.findById(order.getUserId())).thenReturn(Optional.of(User.builder()
                .id(order.getUserId()).email("customer@example.test").build()));

        AdminPaymentResponse result = service.updatePaymentStatus(paymentId, PaymentStatus.PAID);

        assertEquals(PaymentStatus.PAID, result.paymentStatus());
        assertNotNull(result.paidAt());
    }

    @Test
    void rejectsUnchangedAndTerminalPaymentStatuses() {
        UUID paymentId = UUID.randomUUID();
        Order order = Order.builder().id(UUID.randomUUID()).build();
        Payment payment = payment(order, PaymentStatus.PAID);
        when(paymentRepository.findById(paymentId)).thenReturn(Optional.of(payment));

        assertThrows(BadRequestException.class,
                () -> service.updatePaymentStatus(paymentId, PaymentStatus.PAID));
        assertThrows(BadRequestException.class,
                () -> service.updatePaymentStatus(paymentId, PaymentStatus.REFUNDED));
    }

    private Payment payment(Order order, PaymentStatus status) {
        return Payment.builder()
                .id(UUID.randomUUID())
                .order(order)
                .paymentMethod(PaymentMethod.COD)
                .paymentStatus(status)
                .paymentStage(PaymentStage.FULL_PAYMENT)
                .amount(new BigDecimal("120.00"))
                .paidAt(status == PaymentStatus.PAID ? LocalDateTime.now() : null)
                .build();
    }
}