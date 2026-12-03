package elin.le.giftly.product.service;

import elin.le.giftly.exception.model.ResourceNotFoundException;
import elin.le.giftly.product.entity.ProductViewEvent;
import elin.le.giftly.product.repository.ProductRepository;
import elin.le.giftly.product.repository.ProductViewEventRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class ProductViewService {

    private final ProductRepository productRepository;
    private final ProductViewEventRepository productViewEventRepository;

    @Transactional
    public void recordView(UUID productId, UUID visitorId) {
        var product = productRepository.findById(productId)
                .orElseThrow(() -> new ResourceNotFoundException("Product", "id", productId));
        LocalDate today = LocalDate.now();
        if (productViewEventRepository.existsByProductIdAndVisitorIdAndViewedOn(productId, visitorId, today)) {
            return;
        }
        productViewEventRepository.save(ProductViewEvent.builder()
                .product(product)
                .visitorId(visitorId)
                .viewedOn(today)
                .build());
    }
}