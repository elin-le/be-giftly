package elin.le.giftly.cart.controller;

import elin.le.giftly.cart.service.CartService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.verify;

@ExtendWith(MockitoExtension.class)
class CartControllerTest {

    @Mock
    private CartService cartService;
    @InjectMocks
    private CartController controller;

    @Test
    void delegatesCartReadAndMutations() {
        UUID itemId = UUID.randomUUID();

        assertEquals(HttpStatus.OK, controller.getCart().getStatusCode());
        assertEquals(HttpStatus.OK, controller.addCartItem(null).getStatusCode());
        assertEquals(HttpStatus.OK, controller.updateCartItemQuantity(itemId, null).getStatusCode());
        assertEquals(HttpStatus.OK, controller.removeCartItem(itemId).getStatusCode());
        assertEquals(HttpStatus.OK, controller.clearCart().getStatusCode());

        verify(cartService).getCart();
        verify(cartService).addCartItem(null);
        verify(cartService).updateCartItemQuantity(itemId, null);
        verify(cartService).removeCartItem(itemId);
        verify(cartService).clearCart();
    }
}