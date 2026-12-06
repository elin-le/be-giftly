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
        try {
            orderEmailNotificationService.sendOrderConfirmation(event);
        } catch (RuntimeException exception) {
            log.warn("Could not prepare confirmation email for order {}: {}",
                    event.orderId(), exception.getMessage());
        }
    }
}