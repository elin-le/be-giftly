package elin.le.giftly.order.service;

import elin.le.giftly.common.enums.OrderStatus;
import elin.le.giftly.order.entity.Order;
import elin.le.giftly.order.entity.OrderItem;
import elin.le.giftly.order.entity.OrderItemComponent;
import elin.le.giftly.order.event.OrderConfirmedEvent;
import elin.le.giftly.order.repository.OrderItemRepository;
import elin.le.giftly.order.repository.OrderRepository;
import elin.le.giftly.user.entity.Address;
import elin.le.giftly.user.entity.User;
import elin.le.giftly.user.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.mail.MailSendException;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class OrderEmailNotificationServiceTest {

    @Mock
    private JavaMailSender mailSender;
    @Mock
    private OrderRepository orderRepository;
    @Mock
    private OrderItemRepository orderItemRepository;
    @Mock
    private UserRepository userRepository;

    private OrderEmailNotificationService service;

    @BeforeEach
    void setUp() {
        service = new OrderEmailNotificationService(
                mailSender, orderRepository, orderItemRepository, userRepository,
                "leyendanwork@gmail.com", "leyendanwork@gmail.com",
                "leyendanwork@gmail.com", "gmail-app-password", true);
    }

    @Test
    void sendsDifferentRegularOrderConfirmationToCustomerAndAdmin() {
        Order order = sampleOrder();
        stubOrder(order, List.of(regularItem("Hoa hồng tươi", "120000")), "customer@example.test");

        service.sendOrderConfirmation(new OrderConfirmedEvent(order.getId()));

        ArgumentCaptor<SimpleMailMessage> messages = ArgumentCaptor.forClass(SimpleMailMessage.class);
        verify(mailSender, org.mockito.Mockito.times(2)).send(messages.capture());
        List<SimpleMailMessage> sent = messages.getAllValues();
        assertEquals("customer@example.test", sent.get(0).getTo()[0]);
        assertEquals("leyendanwork@gmail.com", sent.get(1).getTo()[0]);
        assertTrue(sent.get(0).getSubject().contains("Đơn hàng ORD-123 đã được xác nhận"));
        assertTrue(sent.get(0).getText().contains("Đơn hàng của bạn đã được admin xác nhận"));
        assertTrue(sent.get(0).getText().contains("Đã xác nhận"));
        assertTrue(sent.get(0).getText().contains("Hoa hồng tươi"));
        assertTrue(sent.get(0).getText().contains("170000 VND"));
        assertTrue(sent.get(1).getSubject().contains("Thông báo đơn hàng mới ORD-123"));
        assertTrue(sent.get(1).getText().contains("Email tài khoản: customer@example.test"));
        assertTrue(sent.get(1).getText().contains("Hoa hồng tươi"));
        assertTrue(!sent.get(0).getSubject().equals(sent.get(1).getSubject()));
        assertTrue(!sent.get(0).getText().equals(sent.get(1).getText()));
    }

    @Test
    void sendsCustomGiftBoxSpecificConfirmationIncludingItsComponents() {
        Order order = sampleOrder();
        OrderItem giftBox = OrderItem.builder()
                .id(UUID.randomUUID())
                .giftBoxConfigId(UUID.randomUUID())
                .itemNameSnapshot("Hộp quà đất nung custom")
                .unitPrice(new BigDecimal("279000"))
                .quantity(1)
                .subtotal(new BigDecimal("279000"))
                .components(List.of(OrderItemComponent.builder()
                        .productNameSnapshot("Ruy băng lụa đỏ")
                        .quantity(1)
                        .unitPrice(new BigDecimal("15000"))
                        .build()))
                .build();
        stubOrder(order, List.of(giftBox), "customer@example.test");

        service.sendOrderConfirmation(new OrderConfirmedEvent(order.getId()));

        ArgumentCaptor<SimpleMailMessage> message = ArgumentCaptor.forClass(SimpleMailMessage.class);
        verify(mailSender, org.mockito.Mockito.times(2)).send(message.capture());
        assertTrue(message.getAllValues().getFirst().getSubject().contains("Hộp quà custom ORD-123"));
        assertTrue(message.getAllValues().getFirst().getText().contains("Hộp quà custom của bạn"));
        assertTrue(message.getAllValues().getFirst().getText().contains("Hộp quà đất nung custom"));
        assertTrue(message.getAllValues().getFirst().getText().contains("Ruy băng lụa đỏ"));
        assertTrue(message.getAllValues().get(1).getSubject().contains("hộp quà custom mới"));
        assertTrue(message.getAllValues().get(1).getText().contains("Yêu cầu xử lý hộp quà custom"));
        assertTrue(!message.getAllValues().getFirst().getText().equals(message.getAllValues().get(1).getText()));
    }

    @Test
    void sendsOnlyOneMessageWhenCustomerUsesAdminEmail() {
        Order order = sampleOrder();
        stubOrder(order, List.of(regularItem("Hoa hồng tươi", "120000")), " leyendanwork@gmail.com ");

        service.sendOrderConfirmation(new OrderConfirmedEvent(order.getId()));

        verify(mailSender).send(org.mockito.ArgumentMatchers.any(SimpleMailMessage.class));
    }

    @Test
    void sendsAdminCopyWhenCustomerHasNoEmail() {
        Order order = sampleOrder();
        stubOrder(order, List.of(regularItem("Hoa hồng tươi", "120000")), null);

        service.sendOrderConfirmation(new OrderConfirmedEvent(order.getId()));

        ArgumentCaptor<SimpleMailMessage> message = ArgumentCaptor.forClass(SimpleMailMessage.class);
        verify(mailSender).send(message.capture());
        assertEquals("leyendanwork@gmail.com", message.getValue().getTo()[0]);
        assertTrue(message.getValue().getText().contains("Email tài khoản: không cung cấp"));
    }

    @Test
    void doesNotSendCustomerCopyWhenCustomerEmailIsBlank() {
        Order order = sampleOrder();
        stubOrder(order, List.of(regularItem("Hoa hồng tươi", "120000")), "  ");

        service.sendOrderConfirmation(new OrderConfirmedEvent(order.getId()));

        ArgumentCaptor<SimpleMailMessage> message = ArgumentCaptor.forClass(SimpleMailMessage.class);
        verify(mailSender).send(message.capture());
        assertEquals("leyendanwork@gmail.com", message.getValue().getTo()[0]);
    }

    @Test
    void continuesSendingAdminCopyWhenCustomerEmailDeliveryFails() {
        Order order = sampleOrder();
        stubOrder(order, List.of(regularItem("Hoa hồng tươi", "120000")), "customer@example.test");
        doThrow(new MailSendException("SMTP unavailable"))
                .doNothing()
                .when(mailSender).send(org.mockito.ArgumentMatchers.any(SimpleMailMessage.class));

        service.sendOrderConfirmation(new OrderConfirmedEvent(order.getId()));

        verify(mailSender, org.mockito.Mockito.times(2))
                .send(org.mockito.ArgumentMatchers.any(SimpleMailMessage.class));
    }

    @Test
    void skipsEmailWhenSmtpAuthenticationIsNotConfigured() {
        Order order = sampleOrder();
        stubOrderOnly(order);
        service = new OrderEmailNotificationService(
                mailSender, orderRepository, orderItemRepository, userRepository,
                "leyendanwork@gmail.com", "leyendanwork@gmail.com",
                "leyendanwork@gmail.com", "", true);

        service.sendOrderConfirmation(new OrderConfirmedEvent(order.getId()));

        org.mockito.Mockito.verifyNoInteractions(mailSender);
    }

    @Test
    void skipsEmailIfOrderIsNotConfirmed() {
        Order order = sampleOrder();
        order.setStatus(OrderStatus.PENDING_CONFIRMATION);
        stubOrderOnly(order);

        service.sendOrderConfirmation(new OrderConfirmedEvent(order.getId()));

        verifyNoInteractions(mailSender);
    }

    private void stubOrder(Order order, List<OrderItem> items, String email) {
        stubOrderOnly(order);
        when(orderItemRepository.findByOrderId(order.getId())).thenReturn(items);
        when(userRepository.findById(order.getUserId())).thenReturn(Optional.of(
                User.builder().id(order.getUserId()).email(email).fullName("Nguyễn Minh Anh").build()));
    }

    private void stubOrderOnly(Order order) {
        when(orderRepository.findById(order.getId())).thenReturn(Optional.of(order));
    }

    private OrderItem regularItem(String itemName, String subtotal) {
        return OrderItem.builder()
                .id(UUID.randomUUID())
                .itemNameSnapshot(itemName)
                .unitPrice(new BigDecimal(subtotal))
                .quantity(1)
                .subtotal(new BigDecimal(subtotal))
                .components(List.of())
                .build();
    }

    private Order sampleOrder() {
        UUID userId = UUID.randomUUID();
        Address address = Address.builder()
                .id(UUID.randomUUID())
                .recipientName("Nguyễn Minh Anh")
                .phone("0901234567")
                .addressLine("12 Nguyễn Huệ")
                .ward("Phường Bến Nghé")
                .city("TP. Hồ Chí Minh")
                .build();
        return Order.builder()
                .id(UUID.randomUUID())
                .userId(userId)
                .orderNumber("ORD-123")
                .subtotal(new BigDecimal("120000"))
                .shippingFee(new BigDecimal("50000"))
                .totalAmount(new BigDecimal("170000"))
                .requiredAdvanceAmount(BigDecimal.ZERO)
                .status(OrderStatus.CONFIRMED)
                .orderedAt(LocalDateTime.of(2026, 12, 4, 12, 0))
                .address(address)
                .build();
    }
}