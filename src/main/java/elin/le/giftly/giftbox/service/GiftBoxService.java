package elin.le.giftly.giftbox.service;

import elin.le.giftly.common.enums.ProductType;
import elin.le.giftly.common.enums.CustomComponentType;
import elin.le.giftly.common.enums.DimensionUnit;
import elin.le.giftly.common.enums.VariantStatus;
import elin.le.giftly.exception.model.BadRequestException;
import elin.le.giftly.exception.model.ResourceNotFoundException;
import elin.le.giftly.giftbox.dto.CreateGiftBoxRequest;
import elin.le.giftly.giftbox.dto.GiftBoxComponentRequest;
import elin.le.giftly.giftbox.dto.GiftBoxItemRequest;
import elin.le.giftly.giftbox.dto.GiftBoxResponse;
import elin.le.giftly.giftbox.dto.SaveGiftBoxItemsRequest;
import elin.le.giftly.giftbox.dto.UpdateGiftBoxRequest;
import elin.le.giftly.giftbox.entity.GiftBoxConfig;
import elin.le.giftly.giftbox.entity.GiftBoxConfigItem;
import elin.le.giftly.giftbox.repository.GiftBoxConfigRepository;
import elin.le.giftly.giftbox.repository.GiftBoxConfigItemRepository;
import elin.le.giftly.product.entity.Product;
import elin.le.giftly.product.entity.ProductImage;
import elin.le.giftly.product.entity.ProductVariant;
import elin.le.giftly.product.entity.GiftBoxVariantDetail;
import elin.le.giftly.product.dto.ProductResponse;
import elin.le.giftly.product.repository.ProductRepository;
import elin.le.giftly.product.repository.ProductVariantRepository;
import elin.le.giftly.user.entity.User;
import elin.le.giftly.user.repository.UserRepository;
import elin.le.giftly.user.service.UserLookup;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class GiftBoxService {

    private final GiftBoxConfigRepository giftBoxConfigRepository;
    private final GiftBoxConfigItemRepository giftBoxConfigItemRepository;
    private final ProductRepository productRepository;
    private final ProductVariantRepository productVariantRepository;
    private final UserRepository userRepository;
    private final GiftBoxPurchaseValidator giftBoxPurchaseValidator;

    @Transactional
    public GiftBoxResponse createGiftBox(CreateGiftBoxRequest request) {
        String email = SecurityContextHolder.getContext().getAuthentication().getName();
        UUID userId = getCurrentUserId(email);
        return createGiftBoxForUser(userId, request);
    }

    @Transactional
    public GiftBoxResponse createGiftBoxForUser(UUID userId, CreateGiftBoxRequest request) {
        GiftBoxConfig config = GiftBoxConfig.builder()
                .userId(userId)
                .build();
        config = giftBoxConfigRepository.save(config);
        replaceGiftBoxSelections(config, request.boxVariantId(),
                request.components() == null ? List.of() : request.components(), request.items());
        return toGiftBoxResponse(config);
    }

    @Transactional
    public GiftBoxResponse updateGiftBoxForAdmin(UUID giftBoxId, UpdateGiftBoxRequest request) {
        GiftBoxConfig config = giftBoxConfigRepository.findById(giftBoxId)
                .orElseThrow(() -> new ResourceNotFoundException("GiftBox", "id", giftBoxId));
        if (config.getPurchasedAt() != null) {
            throw new BadRequestException("A purchased gift box cannot be changed");
        }
        replaceGiftBoxSelections(config, request.boxVariantId(), request.components(), request.items());
        config.setReviewStatus(elin.le.giftly.common.enums.GiftBoxReviewStatus.PENDING);
        config.setReviewNote(null);
        giftBoxPurchaseValidator.validateForSave(giftBoxId, config.getUserId());
        return toGiftBoxResponse(config);
    }

    @Transactional(readOnly = true)
    public GiftBoxResponse getGiftBoxResponseForAdmin(UUID giftBoxId) {
        GiftBoxConfig config = giftBoxConfigRepository.findById(giftBoxId)
                .orElseThrow(() -> new ResourceNotFoundException("GiftBox", "id", giftBoxId));
        return toGiftBoxResponse(config);
    }

    @Transactional
    public GiftBoxResponse updateGiftBox(UUID giftBoxId, UpdateGiftBoxRequest request) {
        UUID userId = getCurrentUserId(SecurityContextHolder.getContext().getAuthentication().getName());
        GiftBoxConfig config = getOwnedConfig(giftBoxId, userId);
        replaceGiftBoxSelections(config, request.boxVariantId(), request.components(), request.items());
        return toGiftBoxResponse(config);
    }

    @Transactional(readOnly = true)
    public List<GiftBoxResponse> getMyGiftBoxes() {
        String email = SecurityContextHolder.getContext().getAuthentication().getName();
        UUID userId = getCurrentUserId(email);

        List<GiftBoxConfig> configs = giftBoxConfigRepository.findByUserIdAndPurchasedAtIsNull(userId);
        return configs.stream()
                .map(this::toGiftBoxResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public GiftBoxResponse getGiftBoxById(UUID id) {
        String email = SecurityContextHolder.getContext().getAuthentication().getName();
        UUID userId = getCurrentUserId(email);

        GiftBoxConfig config = giftBoxConfigRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("GiftBox", "id", id));

        if (!config.getUserId().equals(userId)) {
            throw new BadRequestException("You do not have access to this gift box");
        }
        if (config.getPurchasedAt() != null) {
            throw new ResourceNotFoundException("GiftBox", "id", id);
        }

        return toGiftBoxResponse(config);
    }

    @Transactional
    public void deleteGiftBox(UUID id) {
        String email = SecurityContextHolder.getContext().getAuthentication().getName();
        UUID userId = getCurrentUserId(email);

        GiftBoxConfig config = giftBoxConfigRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("GiftBox", "id", id));

        if (!config.getUserId().equals(userId)) {
            throw new BadRequestException("You do not have access to this gift box");
        }
        if (config.getPurchasedAt() != null) {
            throw new BadRequestException("A purchased gift box cannot be deleted because it is referenced by an order");
        }

        giftBoxConfigRepository.delete(config);
    }

    @Transactional
    public GiftBoxResponse addGiftBoxItem(UUID giftBoxId, elin.le.giftly.giftbox.dto.GiftBoxItemRequest request) {
        String email = SecurityContextHolder.getContext().getAuthentication().getName();
        UUID userId = getCurrentUserId(email);

        GiftBoxConfig config = getOwnedConfig(giftBoxId, userId);

        ProductVariant variant = productVariantRepository.findById(request.productVariantId())
                .orElseThrow(() -> new ResourceNotFoundException("Product Variant", "id", request.productVariantId()));

        if (variant.getProduct().getCustomComponentType() != null) {
            throw new BadRequestException("Custom components must be added through the components endpoint");
        }

        // Validate: no READY_MADE_GIFT_SET in custom box
        if (variant.getProduct().getProductType() == ProductType.READY_MADE_GIFT_SET) {
            throw new BadRequestException("Ready-made gift sets cannot be added to a custom box");
        }

        // Validate: REGULAR products must be custom box eligible
        if (variant.getProduct().getProductType() == ProductType.REGULAR
                && Boolean.FALSE.equals(variant.getProduct().getIsCustomBoxEligible())) {
            throw new BadRequestException("Product is not eligible for custom box: " + variant.getProduct().getName());
        }

        if (variant.getStatus() != VariantStatus.AVAILABLE) {
            throw new BadRequestException("Product variant is not available: " + variant.getSku());
        }

        GiftBoxConfigItem item = GiftBoxConfigItem.builder()
                .config(config)
                .productVariantId(variant.getId())
                .quantity(request.quantity())
                .build();
        giftBoxConfigItemRepository.save(item);
        config.getItems().add(item);
        giftBoxPurchaseValidator.validateForSave(giftBoxId, userId);

        return toGiftBoxResponse(config);
    }

    @Transactional
    public GiftBoxResponse saveGiftBoxItems(UUID giftBoxId, SaveGiftBoxItemsRequest request) {
        String email = SecurityContextHolder.getContext().getAuthentication().getName();
        UUID userId = getCurrentUserId(email);
        GiftBoxConfig config = getOwnedConfig(giftBoxId, userId);

        List<GiftBoxConfigItem> existingItems = giftBoxConfigItemRepository.findByConfigId(giftBoxId);
        List<GiftBoxConfigItem> contentItems = existingItems.stream()
                .filter(item -> item.getComponentType() == null)
                .toList();
        giftBoxConfigItemRepository.deleteAll(contentItems);
        config.getItems().removeAll(contentItems);

        List<GiftBoxConfigItem> items = request.items().stream()
                .map(itemRequest -> toConfigItem(config, itemRequest))
                .toList();
        giftBoxConfigItemRepository.saveAll(items);
        config.getItems().addAll(items);

        giftBoxPurchaseValidator.validateForSave(giftBoxId, userId);
        return toGiftBoxResponse(config);
    }

    private GiftBoxConfigItem toConfigItem(GiftBoxConfig config, GiftBoxItemRequest request) {
        return GiftBoxConfigItem.builder()
                .config(config)
                .productVariantId(request.productVariantId())
                .quantity(request.quantity())
                .build();
    }

    private void replaceGiftBoxSelections(
            GiftBoxConfig config,
            UUID boxVariantId,
            List<GiftBoxComponentRequest> componentRequests,
            List<GiftBoxItemRequest> itemRequests) {
        ProductVariant boxVariant = getVariantAndValidateType(boxVariantId, ProductType.READY_MADE_GIFT_BOX);
        List<GiftBoxConfigItem> replacementItems = new ArrayList<>();
        replacementItems.add(GiftBoxConfigItem.builder()
                .config(config)
                .productVariantId(boxVariant.getId())
                .componentType(CustomComponentType.BOX)
                .quantity(1)
                .build());

        Set<CustomComponentType> selectedComponentTypes = new HashSet<>();
        for (GiftBoxComponentRequest componentRequest : componentRequests) {
            ProductVariant variant = productVariantRepository.findById(componentRequest.productVariantId())
                    .orElseThrow(() -> new ResourceNotFoundException(
                            "Product Variant", "id", componentRequest.productVariantId()));
            CustomComponentType componentType = validateCustomComponent(variant);
            if (!selectedComponentTypes.add(componentType)) {
                throw new BadRequestException("Only one component can be selected for type: " + componentType);
            }
            replacementItems.add(GiftBoxConfigItem.builder()
                    .config(config)
                    .productVariantId(variant.getId())
                    .componentType(componentType)
                    .quantity(1)
                    .build());
        }

        replacementItems.addAll(itemRequests.stream()
                .map(itemRequest -> toConfigItem(config, itemRequest))
                .toList());

        List<GiftBoxConfigItem> existingItems = giftBoxConfigItemRepository.findByConfigId(config.getId());
        if (!existingItems.isEmpty()) {
            giftBoxConfigItemRepository.deleteAll(existingItems);
            config.getItems().removeAll(existingItems);
            giftBoxConfigItemRepository.flush();
        }
        giftBoxConfigItemRepository.saveAll(replacementItems);
        config.getItems().addAll(replacementItems);
        giftBoxPurchaseValidator.validateForSave(config.getId(), config.getUserId());
    }

    @Transactional
    public GiftBoxResponse addGiftBoxComponent(UUID giftBoxId, GiftBoxComponentRequest request) {
        String email = SecurityContextHolder.getContext().getAuthentication().getName();
        UUID userId = getCurrentUserId(email);
        GiftBoxConfig config = getOwnedConfig(giftBoxId, userId);

        ProductVariant variant = productVariantRepository.findById(request.productVariantId())
                .orElseThrow(() -> new ResourceNotFoundException("Product Variant", "id", request.productVariantId()));
        CustomComponentType componentType = validateCustomComponent(variant);
        if (giftBoxConfigItemRepository.findByConfigId(giftBoxId).stream()
                .anyMatch(item -> item.getComponentType() == componentType)) {
            throw new BadRequestException("Only one component can be selected for type: " + componentType);
        }

        GiftBoxConfigItem component = GiftBoxConfigItem.builder()
                .config(config)
                .productVariantId(variant.getId())
                .componentType(componentType)
                .quantity(1)
                .build();
        giftBoxConfigItemRepository.save(component);
        config.getItems().add(component);
        giftBoxPurchaseValidator.validateForSave(giftBoxId, userId);
        return toGiftBoxResponse(config);
    }

    @Transactional
    public GiftBoxResponse removeGiftBoxComponent(UUID giftBoxId, String componentTypeName) {
        String email = SecurityContextHolder.getContext().getAuthentication().getName();
        UUID userId = getCurrentUserId(email);
        GiftBoxConfig config = getOwnedConfig(giftBoxId, userId);

        CustomComponentType componentType;
        try {
            componentType = CustomComponentType.valueOf(componentTypeName.toUpperCase());
        } catch (IllegalArgumentException ex) {
            throw new BadRequestException("Unknown custom component type: " + componentTypeName);
        }
        if (componentType == CustomComponentType.BOX) {
            throw new BadRequestException("The gift box cannot be removed from a custom box");
        }

        GiftBoxConfigItem component = giftBoxConfigItemRepository.findByConfigId(giftBoxId).stream()
                .filter(item -> item.getComponentType() == componentType)
                .findFirst()
                .orElseThrow(() -> new ResourceNotFoundException("GiftBoxComponent", "type", componentType));
        giftBoxConfigItemRepository.delete(component);
        config.getItems().remove(component);
        return toGiftBoxResponse(config);
    }

    @Transactional
    public GiftBoxResponse removeGiftBoxItem(UUID giftBoxId, UUID itemId) {
        String email = SecurityContextHolder.getContext().getAuthentication().getName();
        UUID userId = getCurrentUserId(email);

        GiftBoxConfig config = getOwnedConfig(giftBoxId, userId);

        GiftBoxConfigItem item = giftBoxConfigItemRepository.findById(itemId)
                .orElseThrow(() -> new ResourceNotFoundException("GiftBoxConfigItem", "id", itemId));

        if (!item.getConfig().getId().equals(giftBoxId)) {
            throw new BadRequestException("Item does not belong to this gift box");
        }
        if (item.getComponentType() != null) {
            throw new BadRequestException("Custom components must be removed through the components endpoint");
        }

        giftBoxConfigItemRepository.delete(item);
        config.getItems().remove(item);

        return toGiftBoxResponse(config);
    }

    private GiftBoxResponse toGiftBoxResponse(GiftBoxConfig config) {
        List<GiftBoxConfigItem> items = giftBoxConfigItemRepository.findByConfigId(config.getId());

        BigDecimal totalPrice = BigDecimal.ZERO;
        GiftBoxResponse.BoxProductResponse boxResponse = null;
        List<GiftBoxResponse.ComponentResponse> componentResponses = new ArrayList<>();
        List<GiftBoxResponse.GiftBoxItemResponse> itemResponses = new ArrayList<>();
        ProductVariant boxVariant = null;
        BigDecimal occupiedVolumeCm3 = BigDecimal.ZERO;
        boolean contentDimensionsComplete = true;
        for (GiftBoxConfigItem item : items) {
            ProductVariant variant = productVariantRepository.findById(item.getProductVariantId())
                    .orElseThrow(() -> new ResourceNotFoundException("Product Variant", "id", item.getProductVariantId()));
            Product product = variant.getProduct();
            BigDecimal price = item.getComponentType() == null
                    && product.getProductType() == ProductType.PACKAGING_ACCESSORY
                    ? BigDecimal.ZERO : variant.getPrice();
            BigDecimal subtotal = price.multiply(BigDecimal.valueOf(item.getQuantity()));
            totalPrice = totalPrice.add(subtotal);
            List<ProductResponse.ImageResponse> images = getImageResponses(product, variant);

            if (item.getComponentType() == CustomComponentType.BOX) {
                boxVariant = variant;
                boxResponse = new GiftBoxResponse.BoxProductResponse(
                        variant.getId(), product.getName(), variant.getSku(), price, images);
            } else if (item.getComponentType() != null) {
                componentResponses.add(new GiftBoxResponse.ComponentResponse(
                        variant.getId(), item.getComponentType().name(), product.getName(),
                        variant.getSku(), price, images));
            } else {
                itemResponses.add(new GiftBoxResponse.GiftBoxItemResponse(
                        item.getId(), variant.getId(), product.getName(), variant.getSku(),
                        price, item.getQuantity(), subtotal, images));
                if (!isCapacityAccessory(product)) {
                    BigDecimal itemVolumeCm3 = volumeInCubicCentimeters(
                            variant.getLength(), variant.getWidth(), variant.getHeight(), variant.getDimensionUnit());
                    if (itemVolumeCm3 == null || item.getQuantity() == null || item.getQuantity() < 1) {
                        contentDimensionsComplete = false;
                    } else {
                        occupiedVolumeCm3 = occupiedVolumeCm3.add(
                                itemVolumeCm3.multiply(BigDecimal.valueOf(item.getQuantity())));
                    }
                }
            }
        }

        if (boxResponse == null) {
            throw new ResourceNotFoundException("GiftBoxComponent", "type", CustomComponentType.BOX);
        }

        return new GiftBoxResponse(
                config.getId(),
                boxResponse,
                componentResponses,
                itemResponses,
                totalPrice,
                estimateCapacity(boxVariant, occupiedVolumeCm3, contentDimensionsComplete)
        );
    }

    private GiftBoxResponse.CapacityEstimateResponse estimateCapacity(
            ProductVariant boxVariant,
            BigDecimal occupiedVolumeCm3,
            boolean contentDimensionsComplete) {
        GiftBoxVariantDetail detail = boxVariant.getGiftBoxVariantDetail();
        BigDecimal capacityVolumeCm3 = detail == null ? null : volumeInCubicCentimeters(
                detail.getInnerLength(), detail.getInnerWidth(), detail.getInnerHeight(), detail.getDimensionUnit());
        boolean complete = contentDimensionsComplete && capacityVolumeCm3 != null;
        BigDecimal reportedOccupiedVolume = contentDimensionsComplete
                ? occupiedVolumeCm3.setScale(2, RoundingMode.HALF_UP)
                : null;
        BigDecimal reportedCapacityVolume = capacityVolumeCm3 == null
                ? null
                : capacityVolumeCm3.setScale(2, RoundingMode.HALF_UP);
        BigDecimal fillPercentage = complete
                ? occupiedVolumeCm3.multiply(BigDecimal.valueOf(100))
                        .divide(capacityVolumeCm3, 8, RoundingMode.HALF_UP)
                        .setScale(2, RoundingMode.HALF_UP)
                : null;

        return new GiftBoxResponse.CapacityEstimateResponse(
                reportedOccupiedVolume,
                reportedCapacityVolume,
                fillPercentage,
                complete
        );
    }

    private BigDecimal volumeInCubicCentimeters(
            Double length,
            Double width,
            Double height,
            String dimensionUnit) {
        if (length == null || width == null || height == null || dimensionUnit == null
                || !Double.isFinite(length) || !Double.isFinite(width) || !Double.isFinite(height)
                || length <= 0 || width <= 0 || height <= 0) {
            return null;
        }

        DimensionUnit unit;
        try {
            unit = DimensionUnit.valueOf(dimensionUnit.toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException exception) {
            return null;
        }
        BigDecimal centimetersPerUnit = switch (unit) {
            case MM -> new BigDecimal("0.1");
            case CM -> BigDecimal.ONE;
            case M -> new BigDecimal("100");
        };
        BigDecimal lengthCm = BigDecimal.valueOf(length).multiply(centimetersPerUnit);
        BigDecimal widthCm = BigDecimal.valueOf(width).multiply(centimetersPerUnit);
        BigDecimal heightCm = BigDecimal.valueOf(height).multiply(centimetersPerUnit);
        return lengthCm.multiply(widthCm).multiply(heightCm);
    }

    private boolean isCapacityAccessory(Product product) {
        return product.getProductType() == ProductType.PACKAGING_ACCESSORY
                || product.getProductType() == ProductType.GREETING_CARD;
    }

    private List<ProductResponse.ImageResponse> getImageResponses(Product product, ProductVariant variant) {
        List<ProductImage> images = product.getCommonImages() != null && !product.getCommonImages().isEmpty()
                ? product.getCommonImages() : variant.getImages();
        if (images == null) {
            return List.of();
        }
        return images.stream()
                .map(image -> new ProductResponse.ImageResponse(
                        image.getId(), image.getImageUrl(), image.getPublicId(), image.getSecureUrl(),
                        image.getIsPrimary(), image.getDisplayOrder()))
                .toList();
    }

    private CustomComponentType validateCustomComponent(ProductVariant variant) {
        if (variant.getStatus() != VariantStatus.AVAILABLE) {
            throw new BadRequestException("Product variant is not available: " + variant.getSku());
        }
        CustomComponentType componentType = variant.getProduct().getCustomComponentType();
        if (componentType == null || componentType == CustomComponentType.BOX) {
            throw new BadRequestException("Product is not a selectable custom component: " + variant.getProduct().getName());
        }
        return componentType;
    }

    private GiftBoxConfig getOwnedConfig(UUID giftBoxId, UUID userId) {
        GiftBoxConfig config = giftBoxConfigRepository.findById(giftBoxId)
                .orElseThrow(() -> new ResourceNotFoundException("GiftBox", "id", giftBoxId));
        if (!config.getUserId().equals(userId)) {
            throw new BadRequestException("You do not have access to this gift box");
        }
        if (config.getPurchasedAt() != null) {
            throw new BadRequestException("A purchased gift box can no longer be changed");
        }
        return config;
    }

    private ProductVariant getVariantAndValidateType(UUID variantId, ProductType expectedType) {
        ProductVariant variant = productVariantRepository.findById(variantId)
                .orElseThrow(() -> new ResourceNotFoundException("Product Variant", "id", variantId));

        if (variant.getStatus() != VariantStatus.AVAILABLE) {
            throw new BadRequestException("Product variant is not available: " + variant.getSku());
        }

        if (variant.getProduct().getProductType() != expectedType) {
            throw new BadRequestException(
                    "Product type mismatch: expected " + expectedType + ", got " + variant.getProduct().getProductType()
            );
        }

        return variant;
    }

    private UUID getCurrentUserId(String email) {
        User user = UserLookup.findByLoginIdentifier(userRepository, email)
                .orElseThrow(() -> new ResourceNotFoundException("User", "email", email));
        return user.getId();
    }
}
