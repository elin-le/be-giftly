package elin.le.giftly.giftbox.controller;

import elin.le.giftly.giftbox.service.GiftBoxService;
import elin.le.giftly.order.service.OrderService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;

import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class GiftBoxControllerTest {

    @Mock
    private GiftBoxService giftBoxService;
    @Mock
    private OrderService orderService;
    @InjectMocks
    private GiftBoxController controller;

    @Test
    void delegatesGiftBoxDraftItemComponentAndPurchaseOperations() {
        UUID giftBoxId = UUID.randomUUID();
        UUID itemId = UUID.randomUUID();
        when(giftBoxService.getMyGiftBoxes()).thenReturn(List.of());

        assertEquals(HttpStatus.OK, controller.purchaseGiftBox(giftBoxId, null).getStatusCode());
        assertEquals(HttpStatus.OK, controller.createGiftBox(null).getStatusCode());
        assertEquals(HttpStatus.OK, controller.updateGiftBox(giftBoxId, null).getStatusCode());
        assertEquals(List.of(), controller.getMyGiftBoxes().getBody().getData());
        assertEquals(HttpStatus.OK, controller.getGiftBoxById(giftBoxId).getStatusCode());
        assertEquals(HttpStatus.OK, controller.deleteGiftBox(giftBoxId).getStatusCode());
        assertEquals(HttpStatus.OK, controller.addGiftBoxItem(giftBoxId, null).getStatusCode());
        assertEquals(HttpStatus.OK, controller.saveGiftBoxItems(giftBoxId, null).getStatusCode());
        assertEquals(HttpStatus.OK, controller.addGiftBoxComponent(giftBoxId, null).getStatusCode());
        assertEquals(HttpStatus.OK, controller.removeGiftBoxComponent(giftBoxId, "RIBBON").getStatusCode());
        assertEquals(HttpStatus.OK, controller.removeGiftBoxItem(giftBoxId, itemId).getStatusCode());

        verify(orderService).createGiftBoxOrder(giftBoxId, null);
        verify(giftBoxService).createGiftBox(null);
        verify(giftBoxService).updateGiftBox(giftBoxId, null);
        verify(giftBoxService).getGiftBoxById(giftBoxId);
        verify(giftBoxService).deleteGiftBox(giftBoxId);
        verify(giftBoxService).addGiftBoxItem(giftBoxId, null);
        verify(giftBoxService).saveGiftBoxItems(giftBoxId, null);
        verify(giftBoxService).addGiftBoxComponent(giftBoxId, null);
        verify(giftBoxService).removeGiftBoxComponent(giftBoxId, "RIBBON");
        verify(giftBoxService).removeGiftBoxItem(giftBoxId, itemId);
    }
}