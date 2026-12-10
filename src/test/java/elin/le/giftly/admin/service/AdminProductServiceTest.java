package elin.le.giftly.admin.service;

import elin.le.giftly.admin.dto.CreateGiftBoxDetailRequest;
import elin.le.giftly.admin.dto.CreateProductRequest;
import elin.le.giftly.admin.dto.CreateVariantPolicyRequest;
import elin.le.giftly.admin.dto.CreateVariantRequest;
import elin.le.giftly.admin.dto.UpdateProductRequest;
import elin.le.giftly.admin.dto.UpdateVariantRequest;
import elin.le.giftly.admin.dto.VariantImageRequest;
import elin.le.giftly.cloudinary.service.CloudinaryService;
import elin.le.giftly.common.enums.CustomComponentType;
import elin.le.giftly.common.enums.ProductStatus;
import elin.le.giftly.common.enums.ProductType;
import elin.le.giftly.common.enums.ReturnPolicy;
import elin.le.giftly.common.enums.VariantStatus;
import elin.le.giftly.exception.model.BadRequestException;
import elin.le.giftly.exception.model.ResourceNotFoundException;
import elin.le.giftly.product.entity.Category;
import elin.le.giftly.product.entity.GiftBoxVariantDetail;
import elin.le.giftly.product.entity.Product;
import elin.le.giftly.product.entity.ProductImage;
import elin.le.giftly.product.entity.ProductOptionValue;
import elin.le.giftly.product.entity.ProductVariant;
import elin.le.giftly.product.entity.ProductVariantOptionValue;
import elin.le.giftly.product.entity.ProductVariantPolicy;
import elin.le.giftly.product.repository.CategoryRepository;
import elin.le.giftly.product.repository.GiftBoxVariantDetailRepository;
import elin.le.giftly.product.repository.ProductImageRepository;
import elin.le.giftly.product.repository.ProductOptionValueRepository;
import elin.le.giftly.product.repository.ProductRepository;
import elin.le.giftly.product.repository.ProductVariantPolicyRepository;
import elin.le.giftly.product.repository.ProductVariantRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AdminProductServiceTest {

    @Mock
    private ProductRepository productRepository;
    @Mock
    private CategoryRepository categoryRepository;
    @Mock
    private ProductOptionValueRepository productOptionValueRepository;
    @Mock
    private ProductVariantRepository productVariantRepository;
    @Mock
    private ProductVariantPolicyRepository productVariantPolicyRepository;
    @Mock
    private GiftBoxVariantDetailRepository giftBoxVariantDetailRepository;
    @Mock
    private ProductImageRepository productImageRepository;
    @Mock
    private CloudinaryService cloudinaryService;
    @InjectMocks
    private AdminProductService service;

    @Test
    void delegatesProductQueriesAndReturnsProductById() {
        UUID productId = UUID.randomUUID();
        PageRequest pageable = PageRequest.of(0, 10);
        Page<Product> page = Page.empty(pageable);
        Product product = product(productId);
        when(productRepository.findAll(pageable)).thenReturn(page);
        when(productRepository.findByCategoryId(product.getCategory().getId(), pageable)).thenReturn(page);
        when(productRepository.findByStatus(ProductStatus.AVAILABLE, pageable)).thenReturn(page);
        when(productRepository.findByProductType(ProductType.REGULAR, pageable)).thenReturn(page);
        when(productRepository.findById(productId)).thenReturn(Optional.of(product));

        assertEquals(page, service.getAllProducts(pageable));
        assertEquals(page, service.getProductsByCategory(product.getCategory().getId(), pageable));
        assertEquals(page, service.getProductsByStatus(ProductStatus.AVAILABLE, pageable));
        assertEquals(page, service.getProductsByType(ProductType.REGULAR, pageable));
        assertEquals(product, service.getProductById(productId));
        verify(productRepository).findAll(pageable);
    }

    @Test
    void reportsMissingProductAndCategory() {
        UUID productId = UUID.randomUUID();
        UUID categoryId = UUID.randomUUID();
        when(productRepository.findById(productId)).thenReturn(Optional.empty());
        when(categoryRepository.findById(categoryId)).thenReturn(Optional.empty());

        assertThrows(ResourceNotFoundException.class, () -> service.getProductById(productId));
        assertThrows(ResourceNotFoundException.class, () -> service.createProduct(createRequest(categoryId,
                ProductType.REGULAR, null, null, null)));
    }

    @Test
    void createsProductAndMapsNestedImagesVariantOptionsDetailsAndPolicy() {
        UUID categoryId = UUID.randomUUID();
        UUID optionValueId = UUID.randomUUID();
        Category category = Category.builder().id(categoryId).name("Gifts").build();
        ProductOptionValue optionValue = ProductOptionValue.builder().id(optionValueId).value("Red").build();
        when(categoryRepository.findById(categoryId)).thenReturn(Optional.of(category));
        when(productOptionValueRepository.findAllById(List.of(optionValueId))).thenReturn(List.of(optionValue));
        when(productRepository.save(any(Product.class))).thenAnswer(invocation -> invocation.getArgument(0));

        CreateVariantRequest variantRequest = new CreateVariantRequest("SKU-1", new BigDecimal("20.00"), 4,
                10.0, 8.0, 6.0, "cm", 1.2, "kg", VariantStatus.AVAILABLE, List.of(optionValueId),
                new CreateGiftBoxDetailRequest(11.0, 9.0, 7.0, new BigDecimal("2.00"), "cm", "kg"),
                new CreateVariantPolicyRequest(true, null, 24, ReturnPolicy.RETURNABLE,
                        new BigDecimal("25.00")), List.of(imageRequest("variant-image")), new BigDecimal("8.00"));
        CreateProductRequest request = createRequest(categoryId, ProductType.PACKAGING_ACCESSORY,
                CustomComponentType.RIBBON, List.of(imageRequest("common-image")), List.of(variantRequest));

        Product created = service.createProduct(request);

        assertEquals(category, created.getCategory());
        assertEquals(CustomComponentType.RIBBON, created.getCustomComponentType());
        assertEquals(1, created.getCommonImages().size());
        ProductVariant variant = created.getVariants().getFirst();
        assertEquals(new BigDecimal("8.00"), variant.getCostPrice());
        assertEquals(optionValue, variant.getOptionValues().getFirst().getOptionValue());
        assertEquals(new BigDecimal("2.00"), variant.getGiftBoxVariantDetail().getMaxWeight());
        assertEquals(Boolean.FALSE, variant.getVariantPolicy().getIsBulky());
        assertEquals(1, variant.getImages().size());
    }

    @Test
    void infersDefaultComponentTypesAndRejectsMismatchedTypes() {
        UUID categoryId = UUID.randomUUID();
        when(categoryRepository.findById(categoryId)).thenReturn(Optional.of(Category.builder().id(categoryId).build()));
        when(productRepository.save(any(Product.class))).thenAnswer(invocation -> invocation.getArgument(0));

        assertEquals(CustomComponentType.BOX, service.createProduct(createRequest(categoryId,
                ProductType.READY_MADE_GIFT_BOX, null, null, null)).getCustomComponentType());
        assertEquals(CustomComponentType.ACCESSORY, service.createProduct(createRequest(categoryId,
                ProductType.PACKAGING_ACCESSORY, null, null, null)).getCustomComponentType());
        assertEquals(CustomComponentType.GREETING_CARD, service.createProduct(createRequest(categoryId,
                ProductType.GREETING_CARD, null, null, null)).getCustomComponentType());
        assertNull(service.createProduct(createRequest(categoryId, ProductType.REGULAR, null, null, null))
                .getCustomComponentType());
        assertNull(service.createProduct(createRequest(categoryId, ProductType.READY_MADE_GIFT_SET, null, null, null))
                .getCustomComponentType());
        assertThrows(BadRequestException.class, () -> service.createProduct(createRequest(categoryId,
                ProductType.REGULAR, CustomComponentType.BOX, null, null)));
    }

    @Test
    void updatesProductAndVariantsReplacingImagesAddingVariantsAndSkippingDuplicateSku() {
        UUID productId = UUID.randomUUID();
        UUID categoryId = UUID.randomUUID();
        UUID optionValueId = UUID.randomUUID();
        Category category = Category.builder().id(categoryId).name("New category").build();
        ProductImage retainedCommonImage = image("keep-common");
        ProductImage removedCommonImage = image("remove-common");
        ProductImage noPublicIdImage = ProductImage.builder().imageUrl("old").secureUrl("old").build();
        ProductVariant existingVariant = variant(productId, "SKU-EXISTING");
        existingVariant.setImages(new ArrayList<>(List.of(image("remove-variant"))));
        Product product = Product.builder().id(productId).category(Category.builder().id(UUID.randomUUID()).build())
                .name("Old").productType(ProductType.REGULAR).status(ProductStatus.OUT_OF_STOCK)
                .isCustomBoxEligible(false)
                .commonImages(new ArrayList<>(List.of(retainedCommonImage, removedCommonImage, noPublicIdImage)))
                .variants(new ArrayList<>(List.of(existingVariant))).build();
        when(productRepository.findById(productId)).thenReturn(Optional.of(product));
        when(categoryRepository.findById(categoryId)).thenReturn(Optional.of(category));
        when(productVariantRepository.findByProductIdAndSku(productId, "SKU-NEW"))
                .thenReturn(Optional.empty());
        when(productVariantRepository.findByProductIdAndSku(productId, "SKU-EXISTING"))
                .thenReturn(Optional.of(existingVariant));
        when(productVariantRepository.findById(existingVariant.getId())).thenReturn(Optional.of(existingVariant));
        when(productOptionValueRepository.findAllById(List.of(optionValueId)))
                .thenReturn(List.of(ProductOptionValue.builder().id(optionValueId).value("Gold").build()));
        when(productRepository.save(product)).thenReturn(product);

        UpdateVariantRequest newVariant = updateVariant(null, "SKU-NEW", null, null, null, null, null,
                null, null, null, null, null, null, null, null, null);
        UpdateVariantRequest duplicateSku = updateVariant(null, "SKU-EXISTING", null, null, null, null, null,
                null, null, null, null, null, null, null, null, null);
        UpdateVariantRequest updateExisting = updateVariant(existingVariant.getId(), "SKU-UPDATED",
                new BigDecimal("35.00"), 9, 12.0, 11.0, 10.0, "cm", 2.0, "kg", VariantStatus.AVAILABLE,
                List.of(optionValueId), new CreateGiftBoxDetailRequest(13.0, null, null, null, "cm", null),
                new CreateVariantPolicyRequest(true, true, 48, ReturnPolicy.NO_RETURN, new BigDecimal("50.00")),
                List.of(imageRequest("new-variant-image")), new BigDecimal("14.00"));
        UpdateProductRequest request = new UpdateProductRequest(categoryId, "Updated name", "Updated description",
                ProductType.PACKAGING_ACCESSORY, ProductStatus.AVAILABLE, true,
                List.of(imageRequest("keep-common"), imageRequest("new-common")),
                List.of(newVariant, duplicateSku, updateExisting), CustomComponentType.FILLER);

        Product updated = service.updateProduct(productId, request);

        assertEquals("Updated name", updated.getName());
        assertEquals("Updated description", updated.getDescription());
        assertEquals(category, updated.getCategory());
        assertEquals(CustomComponentType.FILLER, updated.getCustomComponentType());
        assertEquals(2, updated.getCommonImages().size());
        assertEquals(2, updated.getVariants().size());
        ProductVariant added = updated.getVariants().getLast();
        assertEquals("SKU-NEW", added.getSku());
        assertEquals("SKU-UPDATED", existingVariant.getSku());
        assertEquals(new BigDecimal("35.00"), existingVariant.getPrice());
        assertEquals(9, existingVariant.getStockQuantity());
        assertEquals(1, existingVariant.getOptionValues().size());
        assertEquals(13.0, existingVariant.getGiftBoxVariantDetail().getInnerLength());
        assertEquals(48, existingVariant.getVariantPolicy().getShelfLifeHours());
        verify(cloudinaryService).deleteImage("remove-common");
        verify(cloudinaryService).deleteImage("remove-variant");
    }

    @Test
    void rejectsProductAndVariantUpdatesForMissingOrForeignEntities() {
        UUID productId = UUID.randomUUID();
        UUID categoryId = UUID.randomUUID();
        when(productRepository.findById(productId)).thenReturn(Optional.empty());
        assertThrows(ResourceNotFoundException.class, () -> service.updateProduct(productId,
                new UpdateProductRequest(null, null, null, null, null, null, null, null, null)));

        Product product = product(productId);
        when(productRepository.findById(productId)).thenReturn(Optional.of(product));
        when(categoryRepository.findById(categoryId)).thenReturn(Optional.empty());
        assertThrows(ResourceNotFoundException.class, () -> service.updateProduct(productId,
                new UpdateProductRequest(categoryId, null, null, null, null, null, null, null, null)));

        UUID variantId = UUID.randomUUID();
        when(productVariantRepository.findById(variantId)).thenReturn(Optional.empty());
        assertThrows(ResourceNotFoundException.class, () -> service.updateProduct(productId,
                new UpdateProductRequest(null, null, null, null, null, null, null,
                        List.of(updateVariant(variantId, null, null, null, null, null, null,
                                null, null, null, null, null, null, null, null, null)), null)));

        ProductVariant foreignVariant = variant(UUID.randomUUID(), "FOREIGN");
        when(productVariantRepository.findById(variantId)).thenReturn(Optional.of(foreignVariant));
        assertThrows(ResourceNotFoundException.class, () -> service.updateProduct(productId,
                new UpdateProductRequest(null, null, null, null, null, null, null,
                        List.of(updateVariant(variantId, null, null, null, null, null, null,
                                null, null, null, null, null, null, null, null, null)), null)));
    }

    @Test
    void deletesProductAndItsCloudinaryImagesOnlyWhenPublicIdsExist() {
        UUID productId = UUID.randomUUID();
        ProductImage commonImage = image("common");
        ProductImage imageWithoutPublicId = ProductImage.builder().imageUrl("x").secureUrl("x").build();
        ProductVariant variant = variant(productId, "SKU");
        ProductImage variantImage = image("variant");
        when(productRepository.existsById(productId)).thenReturn(true);
        when(productImageRepository.findByProductId(productId)).thenReturn(List.of(commonImage, imageWithoutPublicId));
        when(productVariantRepository.findByProductId(productId)).thenReturn(List.of(variant));
        when(productImageRepository.findByProductVariantId(variant.getId())).thenReturn(List.of(variantImage));

        service.deleteProduct(productId);

        verify(cloudinaryService).deleteImage("common");
        verify(cloudinaryService).deleteImage("variant");
        verify(productRepository).deleteById(productId);
        assertThrows(ResourceNotFoundException.class, () -> service.deleteProduct(UUID.randomUUID()));
    }

    @Test
    void deletesVariantAndItsAssociatedPolicyDetailImages() {
        UUID productId = UUID.randomUUID();
        UUID variantId = UUID.randomUUID();
        Product product = Product.builder().id(productId).variants(new ArrayList<>()).build();
        ProductVariantPolicy policy = ProductVariantPolicy.builder().variant(null).isPerishable(true).build();
        GiftBoxVariantDetail detail = GiftBoxVariantDetail.builder().variant(null).innerLength(1.0).build();
        ProductVariant variant = ProductVariant.builder().id(variantId).product(product).images(new ArrayList<>()).build();
        product.getVariants().add(variant);
        policy.setVariant(variant);
        detail.setVariant(variant);
        when(productVariantRepository.findById(variantId)).thenReturn(Optional.of(variant));
        when(productImageRepository.findByProductVariantId(variantId)).thenReturn(List.of(image("variant")));
        when(productVariantPolicyRepository.findByVariantId(variantId)).thenReturn(policy);
        when(giftBoxVariantDetailRepository.findByVariantId(variantId)).thenReturn(detail);

        service.deleteVariant(productId, variantId);

        assertEquals(0, product.getVariants().size());
        verify(cloudinaryService).deleteImage("variant");
        verify(productVariantPolicyRepository).delete(policy);
        verify(giftBoxVariantDetailRepository).delete(detail);
        verify(productImageRepository).deleteByProductVariantId(variantId);
        verify(productVariantRepository).delete(variant);
        assertThrows(ResourceNotFoundException.class, () -> service.deleteVariant(productId, UUID.randomUUID()));
        assertThrows(ResourceNotFoundException.class, () -> service.deleteVariant(UUID.randomUUID(), variantId));
    }

    @Test
    void updatesVariantOptionsImagesDetailsAndPolicyAndHandlesAbsentRelations() {
        UUID productId = UUID.randomUUID();
        UUID variantId = UUID.randomUUID();
        UUID optionValueId = UUID.randomUUID();
        Product product = Product.builder().id(productId).build();
        ProductVariant variant = variant(productId, "OLD");
        variant.setProduct(product);
        variant.setImages(new ArrayList<>(List.of(image("old-image"))));
        when(productVariantRepository.findById(variantId)).thenReturn(Optional.of(variant));
        when(productOptionValueRepository.findAllById(List.of(optionValueId)))
                .thenReturn(List.of(ProductOptionValue.builder().id(optionValueId).value("XL").build()));
        when(productVariantRepository.save(variant)).thenReturn(variant);

        ProductVariant updated = service.updateVariant(variantId, updateVariant(variantId, "NEW",
                new BigDecimal("40.00"), 12, 20.0, 18.0, 15.0, "cm", 3.0, "kg", VariantStatus.AVAILABLE,
                List.of(optionValueId), new CreateGiftBoxDetailRequest(22.0, 19.0, 16.0,
                        new BigDecimal("4.00"), "cm", "kg"),
                new CreateVariantPolicyRequest(false, true, 72, ReturnPolicy.RETURNABLE,
                        new BigDecimal("30.00")), List.of(imageRequest("new-image")), new BigDecimal("20.00")));

        assertEquals("NEW", updated.getSku());
        assertEquals(new BigDecimal("40.00"), updated.getPrice());
        assertEquals(12, updated.getStockQuantity());
        assertEquals(1, updated.getOptionValues().size());
        assertEquals("new-image", updated.getImages().getFirst().getPublicId());
        assertEquals(22.0, updated.getGiftBoxVariantDetail().getInnerLength());
        assertEquals(Boolean.TRUE, updated.getVariantPolicy().getIsBulky());
        verify(cloudinaryService).deleteImage("old-image");
        verify(productImageRepository).deleteByProductVariantId(variantId);
        assertThrows(ResourceNotFoundException.class, () -> service.updateVariant(UUID.randomUUID(),
                updateVariant(null, null, null, null, null, null, null, null, null, null,
                        null, null, null, null, null, null)));
    }

    @Test
    void updatesProductWithoutOptionalFieldsAndDoesNotDeleteUnchangedImages() {
        UUID productId = UUID.randomUUID();
        ProductImage sameImage = image("same");
        Product product = Product.builder().id(productId).name("Unchanged")
                .productType(ProductType.PACKAGING_ACCESSORY)
                .commonImages(new ArrayList<>(List.of(sameImage))).variants(new ArrayList<>()).build();
        when(productRepository.findById(productId)).thenReturn(Optional.of(product));
        when(productRepository.save(product)).thenReturn(product);

        Product updated = service.updateProduct(productId, new UpdateProductRequest(null, null, null,
                ProductType.PACKAGING_ACCESSORY, null, null, List.of(imageRequest("same")), List.of(), null));

        assertEquals(CustomComponentType.ACCESSORY, updated.getCustomComponentType());
        assertEquals("Unchanged", updated.getName());
        verifyNoInteractions(cloudinaryService);
    }

    private CreateProductRequest createRequest(UUID categoryId, ProductType type, CustomComponentType componentType,
            List<VariantImageRequest> commonImages, List<CreateVariantRequest> variants) {
        return new CreateProductRequest(categoryId, "Gift", "Description", type, ProductStatus.AVAILABLE,
                true, commonImages, variants, componentType);
    }

    private UpdateVariantRequest updateVariant(UUID id, String sku, BigDecimal price, Integer stock,
            Double length, Double width, Double height, String dimensionUnit, Double weight, String weightUnit,
            VariantStatus status, List<UUID> optionValueIds, CreateGiftBoxDetailRequest detail,
            CreateVariantPolicyRequest policy, List<VariantImageRequest> images, BigDecimal costPrice) {
        return new UpdateVariantRequest(id, sku, price, stock, length, width, height, dimensionUnit, weight,
                weightUnit, status, optionValueIds, detail, policy, images, costPrice);
    }

    private VariantImageRequest imageRequest(String publicId) {
        return new VariantImageRequest("https://example.test/" + publicId,
                "https://secure.example.test/" + publicId, publicId, true, 0);
    }

    private ProductImage image(String publicId) {
        return ProductImage.builder().publicId(publicId).imageUrl(publicId).secureUrl(publicId).build();
    }

    private Product product(UUID productId) {
        return Product.builder().id(productId).category(Category.builder().id(UUID.randomUUID()).build())
                .name("Gift").productType(ProductType.REGULAR).status(ProductStatus.AVAILABLE).build();
    }

    private ProductVariant variant(UUID productId, String sku) {
        Product product = Product.builder().id(productId).build();
        return ProductVariant.builder().id(UUID.randomUUID()).product(product).sku(sku)
                .price(new BigDecimal("10.00")).costPrice(BigDecimal.ONE).stockQuantity(2)
                .status(VariantStatus.AVAILABLE).optionValues(new ArrayList<>()).images(new ArrayList<>()).build();
    }
}