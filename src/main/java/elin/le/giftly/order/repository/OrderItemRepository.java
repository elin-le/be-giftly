package elin.le.giftly.order.repository;

import elin.le.giftly.order.entity.OrderItem;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface OrderItemRepository extends JpaRepository<OrderItem, UUID> {
    List<OrderItem> findByOrderId(UUID orderId);
    Optional<OrderItem> findFirstByGiftBoxConfigId(UUID giftBoxConfigId);
    boolean existsByGiftBoxConfigId(UUID giftBoxConfigId);

    @Query("""
            SELECT product.id AS productId, product.name AS productName,
                   category.id AS categoryId, category.name AS categoryName,
                   SUM(item.quantity) AS unitsSold, SUM(item.subtotal) AS revenue,
                   COUNT(DISTINCT purchaseOrder.id) AS paidOrderCount,
                   SUM(CASE WHEN item.unitCostSnapshot IS NULL THEN item.quantity ELSE 0 END) AS missingCostUnits,
                   SUM(CASE WHEN item.unitCostSnapshot IS NULL THEN 0 ELSE item.unitCostSnapshot * item.quantity END) AS costOfGoodsSold
            FROM OrderItem item
            JOIN item.order purchaseOrder
            JOIN ProductVariant variant ON variant.id = item.productVariantId
            JOIN variant.product product
            JOIN product.category category
            WHERE item.productVariantId IS NOT NULL
              AND EXISTS (
                  SELECT payment.id FROM Payment payment
                  WHERE payment.order.id = purchaseOrder.id
                    AND payment.paymentStatus = elin.le.giftly.common.enums.PaymentStatus.PAID
                    AND payment.paidAt >= :from AND payment.paidAt < :to
              )
            GROUP BY product.id, product.name, category.id, category.name
            """)
    List<ProductSalesProjection> findPaidProductSales(@Param("from") LocalDateTime from,
                                                       @Param("to") LocalDateTime to);

    @Query("""
            SELECT SUM(CASE WHEN item.productVariantId IS NOT NULL THEN item.quantity ELSE 0 END) AS totalUnits,
                   SUM(CASE WHEN item.productVariantId IS NOT NULL AND item.unitCostSnapshot IS NULL THEN item.quantity ELSE 0 END) AS missingCostUnits,
                   SUM(CASE WHEN item.productVariantId IS NOT NULL AND item.unitCostSnapshot IS NOT NULL THEN item.unitCostSnapshot * item.quantity ELSE 0 END) AS costOfGoodsSold
            FROM OrderItem item
            WHERE EXISTS (
                SELECT payment.id FROM Payment payment
                WHERE payment.order.id = item.order.id
                  AND payment.paymentStatus = elin.le.giftly.common.enums.PaymentStatus.PAID
                  AND payment.paidAt >= :from AND payment.paidAt < :to
            )
            """)
    CostSummaryProjection findPaidProductCostSummary(@Param("from") LocalDateTime from,
                                                      @Param("to") LocalDateTime to);

    @Query("""
            SELECT SUM(component.quantity * item.quantity) AS totalUnits,
                   SUM(CASE WHEN component.unitCostSnapshot IS NULL THEN component.quantity * item.quantity ELSE 0 END) AS missingCostUnits,
                   SUM(CASE WHEN component.unitCostSnapshot IS NULL THEN 0 ELSE component.unitCostSnapshot * component.quantity * item.quantity END) AS costOfGoodsSold
            FROM OrderItemComponent component JOIN component.orderItem item
            WHERE EXISTS (
                SELECT payment.id FROM Payment payment
                WHERE payment.order.id = item.order.id
                  AND payment.paymentStatus = elin.le.giftly.common.enums.PaymentStatus.PAID
                  AND payment.paidAt >= :from AND payment.paidAt < :to
            )
            """)
    CostSummaryProjection findPaidComponentCostSummary(@Param("from") LocalDateTime from,
                                                        @Param("to") LocalDateTime to);

    interface ProductSalesProjection {
        UUID getProductId();
        String getProductName();
        UUID getCategoryId();
        String getCategoryName();
        long getUnitsSold();
        BigDecimal getRevenue();
        long getPaidOrderCount();
        long getMissingCostUnits();
        BigDecimal getCostOfGoodsSold();
    }

    interface CostSummaryProjection {
        Long getTotalUnits();
        Long getMissingCostUnits();
        BigDecimal getCostOfGoodsSold();
    }
}
