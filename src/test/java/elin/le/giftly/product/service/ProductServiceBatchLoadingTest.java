package elin.le.giftly.product.service;

import elin.le.giftly.common.mapper.ProductMapper;
import elin.le.giftly.product.dto.ProductResponse;
import elin.le.giftly.product.entity.Product;
import elin.le.giftly.product.repository.ProductRepository;
import elin.le.giftly.product.repository.ProductVariantRepository;
import elin.le.giftly.review.dto.ProductReviewSummary;
import elin.le.giftly.review.repository.ReviewRepository;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.Mockito.*;

class ProductServiceBatchLoadingTest {

    private final ProductRepository productRepository = mock(ProductRepository.class);
    private final ProductVariantRepository productVariantRepository = mock(ProductVariantRepository.class);
    private final ProductMapper productMapper = mock(ProductMapper.class);
    private final ReviewRepository reviewRepository = mock(ReviewRepository.class);
    private final ProductService productService = new ProductService(
            productRepository, productVariantRepository, productMapper, reviewRepository);

    @Test
    void loadsVariantsAndReviewSummariesOnceForTheWholePage() {
        Product firstProduct = product(UUID.randomUUID(), "First");
        Product secondProduct = product(UUID.randomUUID(), "Second");
        List<Product> products = List.of(firstProduct, secondProduct);
        List<UUID> productIds = products.stream().map(Product::getId).toList();
        when(productRepository.searchProductsCursor(null, null, null, null, null, null, null, null, 3))
                .thenReturn(products);
        when(productVariantRepository.findByProductIdIn(productIds)).thenReturn(List.of());
        when(reviewRepository.summarizeByProductIds(productIds)).thenReturn(List.of(
                new ProductReviewSummary(firstProduct.getId(), 4.25, 2)));
        when(productMapper.toResponseWithDetails(any(Product.class), anyList())).thenAnswer(invocation -> {
            Product product = invocation.getArgument(0);
            return new ProductResponse(product.getId(), product.getName(), null, null, null, null, null,
                    null, List.of(), List.of(), 0.0, 0L);
        });

        var response = productService.getProducts(null, null, null, null, null, null, null, 2);

        assertEquals(4.25, response.products().get(0).averageRating());
        assertEquals(2L, response.products().get(0).reviewCount());
        assertEquals(0.0, response.products().get(1).averageRating());
        assertEquals(0L, response.products().get(1).reviewCount());
        verify(productVariantRepository).findByProductIdIn(productIds);
        verify(reviewRepository).summarizeByProductIds(productIds);
        verify(productVariantRepository, never()).findByProductId(any());
        verify(reviewRepository, never()).findAverageRatingByProductId(any());
        verify(reviewRepository, never()).countByProductId(any());
    }

    private Product product(UUID id, String name) {
        return Product.builder().id(id).name(name).build();
    }
}