package elin.le.giftly.order.service;

import elin.le.giftly.order.event.OrderConfirmedEvent;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

@Component
@RequiredArgsConstructor
@Slf4j
public class OrderEmailNotificationListener {

    private final OrderEmailNotificationService orderEmailNotificationService;

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void sendOrderConfirmedEmail(OrderConfirmedEvent event) {
        log.info("Received order confirmation email event for order {}", event.orderId());
        try {
            orderEmailNotificationService.sendOrderConfirmation(event);
        } catch (RuntimeException exception) {
            log.error("Could not prepare confirmation email for order {}", event.orderId(), exception);
        }
    }
}