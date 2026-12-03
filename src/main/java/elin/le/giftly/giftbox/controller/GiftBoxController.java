package elin.le.giftly.giftbox.controller;

import elin.le.giftly.common.dto.ApiResponse;
import elin.le.giftly.giftbox.dto.CreateGiftBoxRequest;
import elin.le.giftly.giftbox.dto.GiftBoxItemRequest;
import elin.le.giftly.giftbox.dto.GiftBoxComponentRequest;
import elin.le.giftly.giftbox.dto.GiftBoxResponse;
import elin.le.giftly.giftbox.dto.PurchaseGiftBoxRequest;
import elin.le.giftly.giftbox.dto.SaveGiftBoxItemsRequest;
import elin.le.giftly.giftbox.dto.UpdateGiftBoxRequest;
import elin.le.giftly.giftbox.service.GiftBoxService;
import elin.le.giftly.order.dto.OrderResponse;
import elin.le.giftly.order.service.OrderService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/gift-boxes")
@RequiredArgsConstructor
@Tag(name = "Gift Boxes", description = "Gift box creation and management APIs for customers")
public class GiftBoxController {

    private final GiftBoxService giftBoxService;
    private final OrderService orderService;

    @PostMapping("/{giftBoxId}/purchase")
    @Operation(summary = "Purchase custom gift box", description = "Create an order directly from a saved draft; the draft is then consumed and cannot be purchased again")
    public ResponseEntity<ApiResponse<OrderResponse>> purchaseGiftBox(
            @Parameter(description = "Saved custom gift box ID", required = true)
            @PathVariable UUID giftBoxId,
            @Valid @RequestBody PurchaseGiftBoxRequest request) {
        OrderResponse order = orderService.createGiftBoxOrder(giftBoxId, request);
        return ResponseEntity.ok(ApiResponse.success("Custom gift box order created successfully", order));
    }

    @PostMapping
    @Operation(summary = "Create custom gift box draft", description = "Create and persist a custom gift box draft starting with a selected box variant")
    public ResponseEntity<ApiResponse<GiftBoxResponse>> createGiftBox(
            @Parameter(description = "Gift box selection with box variant, components, and content items", required = true)
            @Valid @RequestBody CreateGiftBoxRequest request) {
        GiftBoxResponse giftBox = giftBoxService.createGiftBox(request);
        return ResponseEntity.ok(ApiResponse.success("Gift box created successfully", giftBox));
    }

    @PutMapping("/{giftBoxId}")
    @Operation(summary = "Update custom gift box draft", description = "Replace the box, selected components, and content items without changing the saved draft ID")
    public ResponseEntity<ApiResponse<GiftBoxResponse>> updateGiftBox(
            @Parameter(description = "Saved custom gift box ID", required = true)
            @PathVariable UUID giftBoxId,
            @Valid @RequestBody UpdateGiftBoxRequest request) {
        GiftBoxResponse giftBox = giftBoxService.updateGiftBox(giftBoxId, request);
        return ResponseEntity.ok(ApiResponse.success("Gift box draft updated successfully", giftBox));
    }

    @GetMapping
    @Operation(summary = "Get my gift boxes", description = "Retrieve unpurchased gift box drafts created by the current user")
    public ResponseEntity<ApiResponse<List<GiftBoxResponse>>> getMyGiftBoxes() {
        List<GiftBoxResponse> giftBoxes = giftBoxService.getMyGiftBoxes();
        return ResponseEntity.ok(ApiResponse.success("Gift boxes retrieved successfully", giftBoxes));
    }

    @GetMapping("/{id}")
    @Operation(summary = "Get gift box by ID", description = "Retrieve a specific unpurchased gift box draft")
    public ResponseEntity<ApiResponse<GiftBoxResponse>> getGiftBoxById(
            @Parameter(description = "Gift box ID", required = true)
            @PathVariable UUID id) {
        GiftBoxResponse giftBox = giftBoxService.getGiftBoxById(id);
        return ResponseEntity.ok(ApiResponse.success("Gift box retrieved successfully", giftBox));
    }

    @DeleteMapping("/{id}")
    @Operation(summary = "Delete gift box", description = "Delete an unpurchased gift box draft created by the current user")
    public ResponseEntity<ApiResponse<Void>> deleteGiftBox(
            @Parameter(description = "Gift box ID to delete", required = true)
            @PathVariable UUID id) {
        giftBoxService.deleteGiftBox(id);
        return ResponseEntity.ok(ApiResponse.success("Gift box deleted successfully", null));
    }

    @PostMapping("/{giftBoxId}/items")
    @Operation(summary = "Add item to gift box", description = "Add a product item to an existing gift box")
    public ResponseEntity<ApiResponse<GiftBoxResponse>> addGiftBoxItem(
            @Parameter(description = "Gift box ID", required = true)
            @PathVariable UUID giftBoxId,
            @Parameter(description = "Item to add with productVariantId and quantity", required = true)
            @Valid @RequestBody GiftBoxItemRequest request) {
        GiftBoxResponse giftBox = giftBoxService.addGiftBoxItem(giftBoxId, request);
        return ResponseEntity.ok(ApiResponse.success("Item added to gift box", giftBox));
    }

    @PutMapping("/{giftBoxId}/items")
    @Operation(summary = "Save gift box items", description = "Replace the selected content items while preserving the box and selected components")
    public ResponseEntity<ApiResponse<GiftBoxResponse>> saveGiftBoxItems(
            @Parameter(description = "Gift box ID", required = true)
            @PathVariable UUID giftBoxId,
            @Valid @RequestBody SaveGiftBoxItemsRequest request) {
        GiftBoxResponse giftBox = giftBoxService.saveGiftBoxItems(giftBoxId, request);
        return ResponseEntity.ok(ApiResponse.success("Gift box items saved successfully", giftBox));
    }

    @PostMapping("/{giftBoxId}/components")
    @Operation(summary = "Add a custom component", description = "Add one product variant for its component type")
    public ResponseEntity<ApiResponse<GiftBoxResponse>> addGiftBoxComponent(
            @Parameter(description = "Gift box ID", required = true)
            @PathVariable UUID giftBoxId,
            @Valid @RequestBody GiftBoxComponentRequest request) {
        GiftBoxResponse giftBox = giftBoxService.addGiftBoxComponent(giftBoxId, request);
        return ResponseEntity.ok(ApiResponse.success("Component added to gift box", giftBox));
    }

    @DeleteMapping("/{giftBoxId}/components/{componentType}")
    @Operation(summary = "Remove a custom component", description = "Remove the selected product for a component type")
    public ResponseEntity<ApiResponse<GiftBoxResponse>> removeGiftBoxComponent(
            @Parameter(description = "Gift box ID", required = true)
            @PathVariable UUID giftBoxId,
            @PathVariable String componentType) {
        GiftBoxResponse giftBox = giftBoxService.removeGiftBoxComponent(giftBoxId, componentType);
        return ResponseEntity.ok(ApiResponse.success("Component removed from gift box", giftBox));
    }

    @DeleteMapping("/{giftBoxId}/items/{itemId}")
    @Operation(summary = "Remove item from gift box", description = "Remove a product item from a gift box")
    public ResponseEntity<ApiResponse<GiftBoxResponse>> removeGiftBoxItem(
            @Parameter(description = "Gift box ID", required = true)
            @PathVariable UUID giftBoxId,
            @Parameter(description = "Item ID to remove", required = true)
            @PathVariable UUID itemId) {
        GiftBoxResponse giftBox = giftBoxService.removeGiftBoxItem(giftBoxId, itemId);
        return ResponseEntity.ok(ApiResponse.success("Item removed from gift box", giftBox));
    }
}
