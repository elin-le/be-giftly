package elin.le.giftly.product.repository;

import elin.le.giftly.product.entity.ProductVariant;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface ProductVariantRepository extends JpaRepository<ProductVariant, UUID> {
    List<ProductVariant> findByProductId(UUID productId);
    List<ProductVariant> findByProductIdIn(Collection<UUID> productIds);
    List<ProductVariant> findByProductIdAndStatus(UUID productId, String status);
    ProductVariant findBySku(String sku);
    Optional<ProductVariant> findByProductIdAndSku(UUID productId, String sku);
}
