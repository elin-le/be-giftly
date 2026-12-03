package elin.le.giftly.product.service;

import elin.le.giftly.product.entity.Product;
import elin.le.giftly.product.repository.ProductRepository;
import elin.le.giftly.product.repository.ProductViewEventRepository;
import org.junit.jupiter.api.Test;

import java.util.Optional;
import java.util.UUID;

import static org.mockito.Mockito.*;

class ProductViewServiceTest {

    private final ProductRepository productRepository = mock(ProductRepository.class);
    private final ProductViewEventRepository viewEventRepository = mock(ProductViewEventRepository.class);
    private final ProductViewService service = new ProductViewService(productRepository, viewEventRepository);

    @Test
    void deduplicatesProductViewForSameVisitorOnSameDay() {
        UUID productId = UUID.randomUUID();
        UUID visitorId = UUID.randomUUID();
        when(productRepository.findById(productId)).thenReturn(Optional.of(mock(Product.class)));
        when(viewEventRepository.existsByProductIdAndVisitorIdAndViewedOn(eq(productId), eq(visitorId), any()))
                .thenReturn(false, true);

        service.recordView(productId, visitorId);
        service.recordView(productId, visitorId);

        verify(viewEventRepository, times(1)).save(any());
    }
}