package elin.le.giftly.admin.controller;

import elin.le.giftly.admin.service.AdminProductService;
import elin.le.giftly.common.enums.ProductStatus;
import elin.le.giftly.common.enums.ProductType;
import elin.le.giftly.product.entity.Product;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AdminProductControllerTest {

    @Mock
    private AdminProductService adminProductService;
    @InjectMocks
    private AdminProductController controller;

    @Test
    void selectsTheMostSpecificProductFilterAndFallsBackToAllProducts() {
        Pageable pageable = PageRequest.of(0, 20);
        UUID categoryId = UUID.randomUUID();
        when(adminProductService.getProductsByCategory(categoryId, pageable)).thenReturn(Page.empty(pageable));
        when(adminProductService.getProductsByStatus(ProductStatus.AVAILABLE, pageable)).thenReturn(Page.empty(pageable));
        when(adminProductService.getProductsByType(ProductType.REGULAR, pageable)).thenReturn(Page.empty(pageable));
        when(adminProductService.getAllProducts(pageable)).thenReturn(Page.empty(pageable));

        assertEquals(HttpStatus.OK, controller.getAllProducts(categoryId, ProductStatus.AVAILABLE,
                ProductType.REGULAR, pageable).getStatusCode());
        assertEquals(HttpStatus.OK, controller.getAllProducts(null, ProductStatus.AVAILABLE,
                ProductType.REGULAR, pageable).getStatusCode());
        assertEquals(HttpStatus.OK, controller.getAllProducts(null, null, ProductType.REGULAR,
                pageable).getStatusCode());
        assertEquals(HttpStatus.OK, controller.getAllProducts(null, null, null,
                pageable).getStatusCode());

        verify(adminProductService).getProductsByCategory(categoryId, pageable);
        verify(adminProductService).getProductsByStatus(ProductStatus.AVAILABLE, pageable);
        verify(adminProductService).getProductsByType(ProductType.REGULAR, pageable);
        verify(adminProductService).getAllProducts(pageable);
    }

    @Test
    void delegatesProductAndVariantMutationsWithCorrectHttpStatuses() {
        UUID productId = UUID.randomUUID();
        UUID variantId = UUID.randomUUID();
        Product product = Product.builder().id(productId).build();
        when(adminProductService.getProductById(productId)).thenReturn(product);

        assertEquals(product, controller.getProductById(productId).getBody().getData());
        assertEquals(HttpStatus.CREATED, controller.createProduct(null).getStatusCode());
        assertEquals(HttpStatus.OK, controller.updateProduct(productId, null).getStatusCode());
        assertEquals(HttpStatus.OK, controller.updateVariant(variantId, null).getStatusCode());
        assertEquals(HttpStatus.OK, controller.deleteProduct(productId).getStatusCode());
        assertEquals(HttpStatus.OK, controller.deleteVariant(productId, variantId).getStatusCode());

        verify(adminProductService).createProduct(null);
        verify(adminProductService).updateProduct(productId, null);
        verify(adminProductService).updateVariant(variantId, null);
        verify(adminProductService).deleteProduct(productId);
        verify(adminProductService).deleteVariant(productId, variantId);
    }
}