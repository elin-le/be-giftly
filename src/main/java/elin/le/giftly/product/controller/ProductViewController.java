package elin.le.giftly.product.controller;

import elin.le.giftly.common.dto.ApiResponse;
import elin.le.giftly.product.dto.RecordProductViewRequest;
import elin.le.giftly.product.service.ProductViewService;
import io.swagger.v3.oas.annotations.Operation;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

@RestController
@RequestMapping("/api/products")
@RequiredArgsConstructor
public class ProductViewController {

    private final ProductViewService productViewService;

    @PostMapping("/{productId}/views")
    @Operation(summary = "Record an anonymous product page view")
    public ResponseEntity<ApiResponse<Void>> recordView(
            @PathVariable UUID productId,
            @Valid @RequestBody RecordProductViewRequest request) {
        productViewService.recordView(productId, request.visitorId());
        return ResponseEntity.ok(ApiResponse.success("Product view recorded", null));
    }
}