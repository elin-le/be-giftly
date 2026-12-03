package elin.le.giftly.product.repository;

import elin.le.giftly.product.entity.ProductViewEvent;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.UUID;

public interface ProductViewEventRepository extends JpaRepository<ProductViewEvent, UUID> {

    boolean existsByProductIdAndVisitorIdAndViewedOn(UUID productId, UUID visitorId, LocalDate viewedOn);

    @Query("""
            SELECT COUNT(DISTINCT event.visitorId) FROM ProductViewEvent event
            WHERE event.product.id = :productId
              AND event.viewedOn >= :from AND event.viewedOn <= :to
            """)
    long countDistinctVisitors(@Param("productId") UUID productId,
                               @Param("from") LocalDate from,
                               @Param("to") LocalDate to);

    @Query("""
            SELECT COUNT(DISTINCT event.visitorId) FROM ProductViewEvent event
            WHERE event.product.id = :productId
              AND event.viewedOn >= :from AND event.viewedOn <= :to
              AND EXISTS (
                  SELECT item.id FROM OrderItem item
                  JOIN item.order purchaseOrder
                  JOIN ProductVariant variant ON variant.id = item.productVariantId
                  JOIN Payment payment ON payment.order.id = purchaseOrder.id
                  WHERE purchaseOrder.visitorId = event.visitorId
                    AND variant.product.id = event.product.id
                    AND payment.paymentStatus = elin.le.giftly.common.enums.PaymentStatus.PAID
                    AND payment.paidAt >= event.viewedAt
                    AND payment.paidAt >= :fromTime AND payment.paidAt < :toTime
              )
            """)
    long countDistinctConvertedVisitors(@Param("productId") UUID productId,
                                        @Param("from") LocalDate from,
                                        @Param("to") LocalDate to,
                                        @Param("fromTime") LocalDateTime fromTime,
                                        @Param("toTime") LocalDateTime toTime);
}