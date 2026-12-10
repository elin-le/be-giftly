package elin.le.giftly.order.controller;

import elin.le.giftly.order.service.OrderService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;

import java.time.LocalDate;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.verify;

@ExtendWith(MockitoExtension.class)
class OrderControllerTest {

    @Mock
    private OrderService orderService;
    @InjectMocks
    private OrderController controller;

    @Test
    void delegatesOrderCreationQueriesAndCancellation() {
        UUID orderId = UUID.randomUUID();
        LocalDate date = LocalDate.of(2026, 12, 8);

        assertEquals(HttpStatus.OK, controller.createOrder(null).getStatusCode());
        assertEquals(HttpStatus.OK, controller.createSingleProductOrder(null).getStatusCode());
        assertEquals(HttpStatus.OK, controller.getMyOrders("cursor", 12, "gift", date,
                date.minusDays(1), date.plusDays(1), null, null, null).getStatusCode());
        assertEquals(HttpStatus.OK, controller.getMyOrderById(orderId).getStatusCode());
        assertEquals(HttpStatus.OK, controller.cancelOrder(orderId).getStatusCode());

        verify(orderService).createOrder(null);
        verify(orderService).createSingleProductOrder(null);
        verify(orderService).getMyOrders("cursor", 12, "gift", date, date.minusDays(1),
                date.plusDays(1), null, null, null);
        verify(orderService).getMyOrderById(orderId);
        verify(orderService).cancelOrder(orderId);
    }
}