package elin.le.giftly.cart.service;

import elin.le.giftly.cart.dto.AddCartItemRequest;
import elin.le.giftly.cart.dto.CartResponse;
import elin.le.giftly.cart.dto.UpdateCartItemQuantityRequest;
import elin.le.giftly.cart.entity.Cart;
import elin.le.giftly.cart.entity.CartItem;
import elin.le.giftly.cart.repository.CartItemRepository;
import elin.le.giftly.cart.repository.CartRepository;
import elin.le.giftly.common.enums.VariantStatus;
import elin.le.giftly.exception.model.BadRequestException;
import elin.le.giftly.exception.model.ResourceNotFoundException;
import elin.le.giftly.product.entity.Product;
import elin.le.giftly.product.entity.ProductImage;
import elin.le.giftly.product.entity.ProductVariant;
import elin.le.giftly.product.repository.ProductVariantRepository;
import elin.le.giftly.user.entity.User;
import elin.le.giftly.user.repository.UserRepository;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class CartServiceTest {

    private static final String EMAIL = "cart-user@example.test";

    @Mock
    private CartRepository cartRepository;
    @Mock
    private CartItemRepository cartItemRepository;
    @Mock
    private ProductVariantRepository productVariantRepository;
    @Mock
    private UserRepository userRepository;
    @InjectMocks
    private CartService service;

    @AfterEach
    void clearSecurityContext() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void createsCartWhenMissingAndReturnsEmptySummary() {
        UUID userId = UUID.randomUUID();
        UUID cartId = UUID.randomUUID();
        authenticate(userId);
        when(cartRepository.findByUserId(userId)).thenReturn(Optional.empty());
        when(cartRepository.save(any(Cart.class))).thenAnswer(invocation -> {
            Cart cart = invocation.getArgument(0);
            cart.setId(cartId);
            return cart;
        });
        when(cartItemRepository.findByCartId(cartId)).thenReturn(List.of());

        CartResponse response = service.getCart();

        assertEquals(cartId, response.id());
        assertEquals(List.of(), response.items());
        assertEquals(BigDecimal.ZERO, response.subtotal());
        assertEquals(0, response.totalItems());
    }

    @Test
    void mapsCartItemsAndSelectsPrimaryOrFallbackThumbnail() {
        UUID userId = UUID.randomUUID();
        UUID cartId = UUID.randomUUID();
        UUID firstVariantId = UUID.randomUUID();
        UUID secondVariantId = UUID.randomUUID();
        UUID thirdVariantId = UUID.randomUUID();
        authenticate(userId);
        Cart cart = cart(userId, cartId);
        CartItem firstItem = item(cart, firstVariantId, 2);
        CartItem secondItem = item(cart, secondVariantId, 1);
        CartItem thirdItem = item(cart, thirdVariantId, 3);
        when(cartRepository.findByUserId(userId)).thenReturn(Optional.of(cart));
        when(cartItemRepository.findByCartId(cartId)).thenReturn(List.of(firstItem, secondItem, thirdItem));
        when(productVariantRepository.findById(firstVariantId)).thenReturn(Optional.of(variant(firstVariantId,
                "First", new BigDecimal("10.00"), 5, VariantStatus.AVAILABLE, List.of(
                        image("first-secondary", false), image("first-primary", true)))));
        when(productVariantRepository.findById(secondVariantId)).thenReturn(Optional.of(variant(secondVariantId,
                "Second", new BigDecimal("5.00"), 5, VariantStatus.AVAILABLE,
                List.of(image("fallback", false)))));
        when(productVariantRepository.findById(thirdVariantId)).thenReturn(Optional.of(variant(thirdVariantId,
                "Third", BigDecimal.ONE, 5, VariantStatus.AVAILABLE, List.of())));

        CartResponse response = service.getCart();

        assertEquals(3, response.items().size());
        assertEquals("first-primary", response.items().get(0).thumbnailUrl());
        assertEquals("fallback", response.items().get(1).thumbnailUrl());
        assertNull(response.items().get(2).thumbnailUrl());
        assertEquals(new BigDecimal("28.00"), response.subtotal());
        assertEquals(6, response.totalItems());
    }

    @Test
    void incrementsExistingItemWhenCombinedQuantityFitsStock() {
        UUID userId = UUID.randomUUID();
        UUID cartId = UUID.randomUUID();
        UUID variantId = UUID.randomUUID();
        authenticate(userId);
        Cart cart = cart(userId, cartId);
        CartItem item = item(cart, variantId, 1);
        cart.getItems().add(item);
        ProductVariant variant = variant(variantId, "Gift", new BigDecimal("15.00"), 4,
                VariantStatus.AVAILABLE, List.of());
        when(cartRepository.findByUserId(userId)).thenReturn(Optional.of(cart));
        when(productVariantRepository.findById(variantId)).thenReturn(Optional.of(variant));
        when(cartItemRepository.findByCartIdAndProductVariantId(cartId, variantId)).thenReturn(Optional.of(item));
        when(cartItemRepository.findByCartId(cartId)).thenReturn(List.of(item));

        CartResponse response = service.addCartItem(new AddCartItemRequest(variantId, 2));

        assertEquals(3, item.getQuantity());
        assertEquals(new BigDecimal("45.00"), response.subtotal());
        verify(cartItemRepository).save(item);
    }

    @Test
    void rejectsUnavailableMissingAndOutOfStockVariants() {
        UUID userId = UUID.randomUUID();
        UUID cartId = UUID.randomUUID();
        UUID variantId = UUID.randomUUID();
        authenticate(userId);
        Cart cart = cart(userId, cartId);
        when(cartRepository.findByUserId(userId)).thenReturn(Optional.of(cart));
        when(productVariantRepository.findById(variantId)).thenReturn(Optional.empty());
        assertThrows(ResourceNotFoundException.class,
                () -> service.addCartItem(new AddCartItemRequest(variantId, 1)));

        when(productVariantRepository.findById(variantId)).thenReturn(Optional.of(variant(variantId, "Gift",
                BigDecimal.ONE, 10, VariantStatus.DISCONTINUED, List.of())));
        assertThrows(BadRequestException.class,
                () -> service.addCartItem(new AddCartItemRequest(variantId, 1)));

        when(productVariantRepository.findById(variantId)).thenReturn(Optional.of(variant(variantId, "Gift",
                BigDecimal.ONE, 1, VariantStatus.AVAILABLE, List.of())));
        assertThrows(BadRequestException.class,
                () -> service.addCartItem(new AddCartItemRequest(variantId, 2)));
    }

    @Test
    void rejectsExistingItemWhenAddedQuantityWouldExceedStock() {
        UUID userId = UUID.randomUUID();
        UUID cartId = UUID.randomUUID();
        UUID variantId = UUID.randomUUID();
        authenticate(userId);
        Cart cart = cart(userId, cartId);
        CartItem item = item(cart, variantId, 2);
        when(cartRepository.findByUserId(userId)).thenReturn(Optional.of(cart));
        when(productVariantRepository.findById(variantId)).thenReturn(Optional.of(variant(variantId,
                "Gift", BigDecimal.ONE, 3, VariantStatus.AVAILABLE, List.of())));
        when(cartItemRepository.findByCartIdAndProductVariantId(cartId, variantId)).thenReturn(Optional.of(item));

        assertThrows(BadRequestException.class,
                () -> service.addCartItem(new AddCartItemRequest(variantId, 2)));
        assertEquals(2, item.getQuantity());
    }

    @Test
    void updatesOwnedItemAndRejectsMissingForeignInvalidAndOverStockItems() {
        UUID userId = UUID.randomUUID();
        UUID cartId = UUID.randomUUID();
        UUID itemId = UUID.randomUUID();
        UUID variantId = UUID.randomUUID();
        authenticate(userId);
        Cart cart = cart(userId, cartId);
        CartItem item = item(cart, variantId, 1);
        item.setId(itemId);
        when(cartItemRepository.findById(itemId)).thenReturn(Optional.of(item));
        when(productVariantRepository.findById(variantId)).thenReturn(Optional.of(variant(variantId,
                "Gift", new BigDecimal("7.00"), 5, VariantStatus.AVAILABLE, List.of())));
        when(cartItemRepository.findByCartId(cartId)).thenReturn(List.of(item));

        CartResponse response = service.updateCartItemQuantity(itemId, new UpdateCartItemQuantityRequest(4));

        assertEquals(4, item.getQuantity());
        assertEquals(new BigDecimal("28.00"), response.subtotal());
        verify(cartItemRepository).save(item);
        assertThrows(ResourceNotFoundException.class, () -> service.updateCartItemQuantity(UUID.randomUUID(),
                new UpdateCartItemQuantityRequest(1)));

        Cart foreignCart = cart(UUID.randomUUID(), UUID.randomUUID());
        CartItem foreignItem = item(foreignCart, variantId, 1);
        when(cartItemRepository.findById(itemId)).thenReturn(Optional.of(foreignItem));
        assertThrows(BadRequestException.class, () -> service.updateCartItemQuantity(itemId,
                new UpdateCartItemQuantityRequest(1)));

        CartItem missingVariantItem = CartItem.builder().id(itemId).cart(cart).quantity(1).build();
        when(cartItemRepository.findById(itemId)).thenReturn(Optional.of(missingVariantItem));
        assertThrows(BadRequestException.class, () -> service.updateCartItemQuantity(itemId,
                new UpdateCartItemQuantityRequest(1)));

        when(cartItemRepository.findById(itemId)).thenReturn(Optional.of(item));
        when(productVariantRepository.findById(variantId)).thenReturn(Optional.empty());
        assertThrows(ResourceNotFoundException.class, () -> service.updateCartItemQuantity(itemId,
                new UpdateCartItemQuantityRequest(1)));

        when(productVariantRepository.findById(variantId)).thenReturn(Optional.of(variant(variantId,
                "Gift", BigDecimal.ONE, 2, VariantStatus.AVAILABLE, List.of())));
        assertThrows(BadRequestException.class, () -> service.updateCartItemQuantity(itemId,
                new UpdateCartItemQuantityRequest(3)));
    }

    @Test
    void removesOwnedItemAndChecksCartOwnership() {
        UUID userId = UUID.randomUUID();
        UUID cartId = UUID.randomUUID();
        UUID itemId = UUID.randomUUID();
        UUID variantId = UUID.randomUUID();
        authenticate(userId);
        Cart cart = cart(userId, cartId);
        CartItem item = item(cart, variantId, 1);
        item.setId(itemId);
        cart.getItems().add(item);
        when(cartItemRepository.findById(itemId)).thenReturn(Optional.of(item));
        when(cartItemRepository.findByCartId(cartId)).thenReturn(List.of());

        CartResponse response = service.removeCartItem(itemId);

        assertEquals(0, response.items().size());
        assertEquals(0, cart.getItems().size());
        verify(cartItemRepository).delete(item);
        assertThrows(ResourceNotFoundException.class, () -> service.removeCartItem(UUID.randomUUID()));

        Cart foreignCart = cart(UUID.randomUUID(), UUID.randomUUID());
        CartItem foreignItem = item(foreignCart, variantId, 1);
        when(cartItemRepository.findById(itemId)).thenReturn(Optional.of(foreignItem));
        assertThrows(BadRequestException.class, () -> service.removeCartItem(itemId));
    }

    @Test
    void clearsExistingCartAndRejectsMissingCartOrUser() {
        UUID userId = UUID.randomUUID();
        UUID cartId = UUID.randomUUID();
        authenticate(userId);
        Cart cart = cart(userId, cartId);
        when(cartRepository.findByUserId(userId)).thenReturn(Optional.of(cart));

        service.clearCart();

        verify(cartItemRepository).deleteAllByCartId(cartId);
        when(cartRepository.findByUserId(userId)).thenReturn(Optional.empty());
        assertThrows(ResourceNotFoundException.class, () -> service.clearCart());

        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken("missing@example.test", "password"));
        assertThrows(ResourceNotFoundException.class, () -> service.clearCart());
    }

    private void authenticate(UUID userId) {
        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken(EMAIL, "password"));
        when(userRepository.findByEmail(EMAIL)).thenReturn(Optional.of(User.builder().id(userId).email(EMAIL).build()));
    }

    private Cart cart(UUID userId, UUID cartId) {
        return Cart.builder().id(cartId).userId(userId).items(new ArrayList<>()).build();
    }

    private CartItem item(Cart cart, UUID variantId, int quantity) {
        return CartItem.builder().id(UUID.randomUUID()).cart(cart).productVariantId(variantId).quantity(quantity).build();
    }

    private ProductVariant variant(UUID variantId, String name, BigDecimal price, int stock,
            VariantStatus status, List<ProductImage> images) {
        return ProductVariant.builder().id(variantId).product(Product.builder().name(name).build())
                .price(price).stockQuantity(stock).status(status).images(new ArrayList<>(images)).build();
    }

    private ProductImage image(String publicId, boolean primary) {
        return ProductImage.builder().publicId(publicId).secureUrl(publicId).isPrimary(primary).build();
    }
}