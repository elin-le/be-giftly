package elin.le.giftly.product.service;

import elin.le.giftly.product.entity.Product;
import elin.le.giftly.product.repository.ProductRepository;
import elin.le.giftly.product.repository.ProductViewEventRepository;
import org.junit.jupiter.api.Test;

import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.mockito.Mockito.*;

class ProductViewServiceTest {

    private final ProductRepository productRepository = mock(ProductRepository.class);
    private final ProductViewEventRepository viewEventRepository = mock(ProductViewEventRepository.class);
    private final ProductViewService service = new ProductViewService(productRepository, viewEventRepository);

    @Test
    void toleratesDuplicateViewInsertFromConcurrentRequests() {
        UUID productId = UUID.randomUUID();
        UUID visitorId = UUID.randomUUID();
        when(productRepository.findById(productId)).thenReturn(Optional.of(mock(Product.class)));
        when(viewEventRepository.insertIfAbsent(eq(productId), eq(visitorId), any()))
                .thenReturn(1, 0);

        assertDoesNotThrow(() -> {
            service.recordView(productId, visitorId);
            service.recordView(productId, visitorId);
        });

        verify(viewEventRepository, times(2)).insertIfAbsent(eq(productId), eq(visitorId), any());
        verify(viewEventRepository, never()).save(any());
    }
}