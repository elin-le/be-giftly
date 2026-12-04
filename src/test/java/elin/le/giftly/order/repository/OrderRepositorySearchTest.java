package elin.le.giftly.order.repository;

import elin.le.giftly.common.enums.OrderStatus;
import elin.le.giftly.order.entity.Order;
import elin.le.giftly.order.entity.OrderItem;
import elin.le.giftly.order.entity.OrderItemComponent;
import elin.le.giftly.user.entity.Address;
import elin.le.giftly.user.repository.AddressRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.data.domain.PageRequest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;

@SpringBootTest(properties = {
        "spring.datasource.url=jdbc:h2:mem:order_search_test;DB_CLOSE_DELAY=-1",
        "spring.jpa.properties.hibernate.dialect=org.hibernate.dialect.H2Dialect",
        "spring.datasource.hikari.connection-init-sql=CREATE DOMAIN IF NOT EXISTS \"TEXT\" AS CLOB"
})
@ActiveProfiles("test")
@Transactional
class OrderRepositorySearchTest {

    @Autowired
    private OrderRepository orderRepository;

    @Autowired
    private AddressRepository addressRepository;

    private Address address;

    @BeforeEach
    void setUp() {
        address = addressRepository.saveAndFlush(Address.builder()
                .userId(UUID.randomUUID())
                .recipientName("Demo Customer")
                .phone("0900000000")
                .addressLine("1 Demo Street")
                .build());
    }

    @Test
    void searchesItemAndCustomGiftBoxComponentNamesWithinUserDateAndAmountFilters() {
        UUID userId = UUID.randomUUID();
        UUID anotherUserId = UUID.randomUUID();
        LocalDate orderDate = LocalDate.of(2026, 11, 28);
        Order matchingOrder = saveOrder(
                userId,
                "135000.00",
                orderDate.atTime(12, 30),
                "Gấu bông Teddy",
                "Hộp quà đất nung");
        saveOrder(userId, "200000.00", orderDate.plusDays(1).atTime(10, 0), "Nến thơm", null);
        saveOrder(anotherUserId, "135000.00", orderDate.atTime(13, 0), "Gấu bông Teddy", null);

        var productNameMatches = orderRepository.findMyOrders(
                userId,
                "%teddy%",
                orderDate.atStartOfDay(),
                orderDate.plusDays(1).atStartOfDay(),
                null,
                new BigDecimal("135000.00"),
                new BigDecimal("135000.00"),
                null,
                PageRequest.of(0, 20));
        var customBoxNameMatches = orderRepository.findMyOrders(
                userId,
                "%đất nung%",
                orderDate.atStartOfDay(),
                orderDate.plusDays(1).atStartOfDay(),
                new BigDecimal("135000.00"),
                null,
                null,
                null,
                PageRequest.of(0, 20));

        assertEquals(List.of(matchingOrder.getId()), productNameMatches.stream().map(Order::getId).toList());
        assertEquals(List.of(matchingOrder.getId()), customBoxNameMatches.stream().map(Order::getId).toList());
    }

    @Test
    void returnsUsersOrdersWhenOptionalFiltersAreAbsent() {
        UUID userId = UUID.randomUUID();
        Order firstOrder = saveOrder(
                userId,
                "135000.00",
                LocalDateTime.of(2026, 11, 28, 12, 30),
                "Gấu bông Teddy",
                null);
        Order secondOrder = saveOrder(
                userId,
                "200000.00",
                LocalDateTime.of(2026, 11, 27, 10, 0),
                "Nến thơm",
                null);

        var orders = orderRepository.findMyOrders(
                userId,
                "%",
                null,
                null,
                null,
                null,
                null,
                null,
                PageRequest.of(0, 20));

        assertEquals(List.of(firstOrder.getId(), secondOrder.getId()), orders.stream().map(Order::getId).toList());
    }

    private Order saveOrder(
            UUID userId,
            String totalAmount,
            LocalDateTime orderedAt,
            String itemName,
            String componentName) {
        OrderItem item = OrderItem.builder()
                .itemNameSnapshot(itemName)
                .skuSnapshot("DEMO-SKU")
                .unitPrice(new BigDecimal(totalAmount))
                .quantity(1)
                .subtotal(new BigDecimal(totalAmount))
                .components(new ArrayList<>())
                .build();
        if (componentName != null) {
            item.getComponents().add(OrderItemComponent.builder()
                    .productNameSnapshot(componentName)
                    .skuSnapshot("BOX-SKU")
                    .quantity(1)
                    .unitPrice(new BigDecimal("0.00"))
                    .orderItem(item)
                    .build());
        }
        Order order = Order.builder()
                .userId(userId)
                .address(address)
                .orderNumber("ORD-" + UUID.randomUUID())
                .subtotal(new BigDecimal(totalAmount))
                .shippingFee(BigDecimal.ZERO)
                .totalAmount(new BigDecimal(totalAmount))
                .requiredAdvanceAmount(BigDecimal.ZERO)
                .status(OrderStatus.PENDING_CONFIRMATION)
                .orderedAt(orderedAt)
                .items(new ArrayList<>(List.of(item)))
                .build();
        item.setOrder(order);
        return orderRepository.saveAndFlush(order);
    }
}