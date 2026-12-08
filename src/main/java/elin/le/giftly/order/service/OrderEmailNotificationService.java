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
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;

@Service
@Slf4j
public class OrderEmailNotificationService {

    private final JavaMailSender mailSender;
    private final OrderRepository orderRepository;
    private final OrderItemRepository orderItemRepository;
    private final UserRepository userRepository;
    private final String from;
    private final String adminRecipient;
    private final String smtpUsername;
    private final String smtpPassword;
    private final boolean smtpAuth;

    public OrderEmailNotificationService(
            JavaMailSender mailSender,
            OrderRepository orderRepository,
            OrderItemRepository orderItemRepository,
            UserRepository userRepository,
            @Value("${giftly.order-email.from}") String from,
            @Value("${giftly.order-email.admin-recipient}") String adminRecipient,
            @Value("${spring.mail.username:}") String smtpUsername,
            @Value("${spring.mail.password:}") String smtpPassword,
            @Value("${spring.mail.properties.mail.smtp.auth:true}") boolean smtpAuth) {
        this.mailSender = mailSender;
        this.orderRepository = orderRepository;
        this.orderItemRepository = orderItemRepository;
        this.userRepository = userRepository;
        this.from = from;
        this.adminRecipient = adminRecipient;
        this.smtpUsername = smtpUsername;
        this.smtpPassword = smtpPassword;
        this.smtpAuth = smtpAuth;
    }

    @Transactional(readOnly = true, propagation = Propagation.REQUIRES_NEW)
    public void sendOrderConfirmation(OrderConfirmedEvent event) {
        Order order = orderRepository.findById(event.orderId()).orElse(null);
        if (order == null || order.getStatus() != OrderStatus.CONFIRMED) {
            log.warn("Order confirmation email skipped because order {} is missing or not confirmed", event.orderId());
            return;
        }

        if (smtpAuth && (smtpUsername.isBlank() || smtpPassword.isBlank())) {
            log.warn("Order email skipped for {}: SMTP authentication is enabled but usernameConfigured={}, passwordConfigured={}",
                    order.getOrderNumber(), !smtpUsername.isBlank(), !smtpPassword.isBlank());
            return;
        }

        List<OrderItem> items = orderItemRepository.findByOrderId(order.getId());
        User customer = userRepository.findById(order.getUserId()).orElse(null);
        boolean customGiftBox = items.stream().anyMatch(item -> item.getGiftBoxConfigId() != null);
        String customerEmail = normalizeEmail(customer == null ? null : customer.getEmail());
        String adminEmail = normalizeEmail(adminRecipient);
        if (customerEmail == null && adminEmail == null) {
            log.warn("Order email skipped because no recipient email is configured for {}", order.getOrderNumber());
            return;
        }

        if (customerEmail != null && !customerEmail.equalsIgnoreCase(adminEmail == null ? "" : adminEmail)) {
            sendEmail(customerEmail, "customer", buildCustomerSubject(order, customGiftBox),
                    buildCustomerOrderDetails(order, items, customer, customGiftBox), order);
        }
        if (adminEmail != null) {
            sendEmail(adminEmail, "admin", buildAdminSubject(order, customGiftBox),
                    buildAdminOrderDetails(order, items, customer, customGiftBox), order);
        }
    }

    private void sendEmail(String recipient, String recipientType, String subject, String text, Order order) {
        try {
            SimpleMailMessage message = new SimpleMailMessage();
            message.setFrom(from);
            message.setTo(recipient);
            message.setSubject(subject);
            message.setText(text);
            mailSender.send(message);
            log.info("Sent order email for {} to {} recipient", order.getOrderNumber(), recipientType);
        } catch (RuntimeException exception) {
            log.error("Could not send order email for {} to {} recipient",
                    order.getOrderNumber(), recipientType, exception);
        }
    }

    private String buildCustomerSubject(Order order, boolean customGiftBox) {
        return customGiftBox
                ? "Giftly - Hộp quà custom " + order.getOrderNumber() + " đã được xác nhận"
                : "Giftly - Đơn hàng " + order.getOrderNumber() + " đã được xác nhận";
    }

    private String buildAdminSubject(Order order, boolean customGiftBox) {
        return customGiftBox
                ? "Giftly - Thông báo hộp quà custom mới " + order.getOrderNumber()
                : "Giftly - Thông báo đơn hàng mới " + order.getOrderNumber();
    }

    private String buildCustomerOrderDetails(Order order, List<OrderItem> items, User customer, boolean customGiftBox) {
        StringBuilder details = new StringBuilder()
                .append("Xin chào")
                .append(customer == null || customer.getFullName() == null ? " bạn" : " " + customer.getFullName())
                .append(",\n\n")
                .append(customGiftBox
                        ? "Hộp quà custom của bạn đã được admin xác nhận. Giftly sẽ chuẩn bị cấu hình quà tặng theo lựa chọn đã lưu.\n\n"
                        : "Đơn hàng của bạn đã được admin xác nhận và chuyển sang khâu xử lý.\n\n")
                .append("Mã đơn hàng: ").append(order.getOrderNumber()).append('\n')
                .append("Thời gian đặt: ").append(order.getOrderedAt()).append('\n')
                .append("Trạng thái: Đã xác nhận\n\n");

        appendItems(details, items, customGiftBox);
        appendDeliveryAndTotals(details, order);
        return details.toString();
    }

    private String buildAdminOrderDetails(Order order, List<OrderItem> items, User customer, boolean customGiftBox) {
        String customerName = customer == null || customer.getFullName() == null || customer.getFullName().isBlank()
                ? "không cung cấp"
                : customer.getFullName();
        String customerEmail = normalizeEmail(customer == null ? null : customer.getEmail());
        StringBuilder details = new StringBuilder()
                .append(customGiftBox
                        ? "Yêu cầu xử lý hộp quà custom đã được xác nhận. Vui lòng kiểm tra cấu hình và chuẩn bị đơn hàng.\n\n"
                        : "Đơn hàng lẻ đã được xác nhận và cần được xử lý.\n\n")
                .append("Thông tin khách hàng:\n")
                .append("Tên tài khoản: ").append(customerName).append('\n')
                .append("Email tài khoản: ").append(customerEmail == null ? "không cung cấp" : customerEmail).append('\n')
                .append("Mã đơn hàng: ").append(order.getOrderNumber()).append('\n')
                .append("Thời gian đặt: ").append(order.getOrderedAt()).append('\n')
                .append("Trạng thái: Đã xác nhận\n\n");

        appendItems(details, items, customGiftBox);
        appendDeliveryAndTotals(details, order);
        return details.toString();
    }

    private void appendItems(StringBuilder details, List<OrderItem> items, boolean customGiftBox) {
        details.append(customGiftBox ? "Chi tiết hộp quà và các món hàng:\n" : "Chi tiết sản phẩm:\n");
        for (OrderItem item : items) {
            details.append(item.getGiftBoxConfigId() == null ? "- Sản phẩm: " : "- Hộp quà custom: ")
                    .append(item.getItemNameSnapshot())
                    .append(" × ").append(item.getQuantity())
                    .append(" — ").append(formatMoney(item.getSubtotal())).append('\n');
            for (OrderItemComponent component : item.getComponents()) {
                details.append("  + ");
                if (component.getComponentRole() != null) {
                    details.append(component.getComponentRole()).append(": ");
                }
                details.append(component.getProductNameSnapshot())
                        .append(" × ").append(component.getQuantity())
                        .append(" — ").append(formatMoney(component.getUnitPrice())).append(" / món\n");
                if (component.getMessageText() != null && !component.getMessageText().isBlank()) {
                    details.append("    Lời nhắn: ").append(component.getMessageText()).append('\n');
                }
            }
        }
        details.append('\n');
    }

    private void appendDeliveryAndTotals(StringBuilder details, Order order) {
        Address address = order.getAddress();
        details.append("\nThông tin giao hàng:\n")
                .append(address.getRecipientName()).append(" — ").append(address.getPhone()).append('\n')
                .append(address.getAddressLine());
        appendIfPresent(details, address.getWard());
        appendIfPresent(details, address.getDistrict());
        appendIfPresent(details, address.getCity());
        details.append("\n\n")
                .append("Tạm tính: ").append(formatMoney(order.getSubtotal())).append('\n')
                .append("Phí giao hàng: ").append(formatMoney(order.getShippingFee())).append('\n')
                .append("Tổng thanh toán: ").append(formatMoney(order.getTotalAmount())).append('\n')
                .append("Cần thanh toán trước: ").append(formatMoney(order.getRequiredAdvanceAmount())).append('\n');
    }

    private void appendIfPresent(StringBuilder text, String value) {
        if (value != null && !value.isBlank()) {
            text.append(", ").append(value);
        }
    }

    private String formatMoney(BigDecimal amount) {
        return (amount == null ? "0" : amount.toPlainString()) + " VND";
    }

    private String normalizeEmail(String email) {
        return email == null || email.isBlank() ? null : email.trim();
    }
}