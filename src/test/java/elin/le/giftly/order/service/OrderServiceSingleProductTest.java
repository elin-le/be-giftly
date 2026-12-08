package elin.le.giftly.order.service;

import elin.le.giftly.cart.repository.CartItemRepository;
import elin.le.giftly.cart.repository.CartRepository;
import elin.le.giftly.common.enums.OrderStatus;
import elin.le.giftly.common.enums.ProductStatus;
import elin.le.giftly.common.enums.ProductType;
import elin.le.giftly.common.enums.VariantStatus;
import elin.le.giftly.exception.model.BadRequestException;
import elin.le.giftly.order.dto.CreateSingleProductOrderRequest;
import elin.le.giftly.order.dto.OrderResponse;
import elin.le.giftly.order.entity.Order;
import elin.le.giftly.order.repository.OrderItemRepository;
import elin.le.giftly.order.repository.OrderRepository;
import elin.le.giftly.product.entity.Product;
import elin.le.giftly.product.entity.ProductVariant;
import elin.le.giftly.product.repository.ProductVariantPolicyRepository;
import elin.le.giftly.product.repository.ProductVariantRepository;
import elin.le.giftly.user.entity.Address;
import elin.le.giftly.user.entity.User;
import elin.le.giftly.user.repository.AddressRepository;
import elin.le.giftly.user.repository.UserRepository;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.Spy;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class OrderServiceSingleProductTest {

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
    private elin.le.giftly.giftbox.service.GiftBoxPurchaseValidator giftBoxPurchaseValidator;
    @Mock
    private UserRepository userRepository;
    @Mock
    private AddressRepository addressRepository;
    @Spy
    private DeliveryFeeService deliveryFeeService;
    @InjectMocks
    private OrderService orderService;

    @AfterEach
    void clearSecurityContext() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void createsOrderForRequestedVariantWithoutReadingOrClearingCart() {
        UUID userId = UUID.randomUUID();
        UUID addressId = UUID.randomUUID();
        UUID variantId = UUID.randomUUID();
        UUID orderId = UUID.randomUUID();
        UUID visitorId = UUID.randomUUID();
        String email = "single-product-buyer@example.test";
        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken(email, "password"));

        Product product = Product.builder()
                .name("Teddy bear")
                .productType(ProductType.REGULAR)
                .status(ProductStatus.AVAILABLE)
                .build();
        ProductVariant variant = ProductVariant.builder()
                .id(variantId)
                .product(product)
                .sku("TEDDY-001")
                .price(new BigDecimal("50000.00"))
                .costPrice(new BigDecimal("25000"))
                .stockQuantity(5)
                .status(VariantStatus.AVAILABLE)
                .build();
        Address address = Address.builder()
                .id(addressId)
                .userId(userId)
                .recipientName("Buyer")
                .phone("0900000000")
                .addressLine("123 Main Street")
                .provinceCode("79")
                .city("Ho Chi Minh City")
                .build();
        AtomicReference<Order> savedOrder = new AtomicReference<>();

        when(userRepository.findByEmail(email)).thenReturn(Optional.of(User.builder().id(userId).email(email).build()));
        when(addressRepository.findById(addressId)).thenReturn(Optional.of(address));
        when(productVariantRepository.findById(variantId)).thenReturn(Optional.of(variant));
        when(productVariantPolicyRepository.findByVariantId(variantId)).thenReturn(null);
        when(orderRepository.save(any(Order.class))).thenAnswer(invocation -> {
            Order order = invocation.getArgument(0);
            order.setId(orderId);
            savedOrder.set(order);
            return order;
        });
        when(orderItemRepository.findByOrderId(orderId)).thenAnswer(invocation -> savedOrder.get().getItems());

        OrderResponse response = orderService.createSingleProductOrder(
                new CreateSingleProductOrderRequest(variantId, addressId, 2, visitorId));

        assertEquals(new BigDecimal("100000.00"), response.subtotal());
        assertEquals(new BigDecimal("35000"), response.shippingFee());
        assertEquals(new BigDecimal("135000.00"), response.totalAmount());
        assertEquals(OrderStatus.PENDING_CONFIRMATION, response.status());
        assertEquals(1, response.items().size());
        assertEquals(variantId, response.items().getFirst().productVariantId());
        assertEquals(2, response.items().getFirst().quantity());
        assertEquals(visitorId, savedOrder.get().getVisitorId());
        assertEquals(3, variant.getStockQuantity());
        verify(productVariantRepository).save(variant);
        verifyNoInteractions(cartRepository, cartItemRepository);
    }

    @Test
    void rejectsSingleProductOrderWhenRequestedQuantityExceedsStock() {
        UUID userId = UUID.randomUUID();
        UUID addressId = UUID.randomUUID();
        UUID variantId = UUID.randomUUID();
        String email = "single-product-buyer@example.test";
        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken(email, "password"));

        Product product = Product.builder()
                .name("Teddy bear")
                .productType(ProductType.REGULAR)
                .status(ProductStatus.AVAILABLE)
                .build();
        ProductVariant variant = ProductVariant.builder()
                .id(variantId)
                .product(product)
                .sku("TEDDY-001")
                .price(new BigDecimal("50000.00"))
                .stockQuantity(1)
                .status(VariantStatus.AVAILABLE)
                .build();
        Address address = Address.builder().id(addressId).userId(userId).build();
        when(userRepository.findByEmail(email)).thenReturn(Optional.of(User.builder().id(userId).email(email).build()));
        when(addressRepository.findById(addressId)).thenReturn(Optional.of(address));
        when(productVariantRepository.findById(variantId)).thenReturn(Optional.of(variant));

        assertThrows(BadRequestException.class, () -> orderService.createSingleProductOrder(
                new CreateSingleProductOrderRequest(variantId, addressId, 2, null)));

        assertEquals(1, variant.getStockQuantity());
        verifyNoInteractions(orderRepository, orderItemRepository, cartRepository, cartItemRepository);
    }
}