package elin.le.giftly.order.repository;

import elin.le.giftly.common.enums.OrderStatus;
import elin.le.giftly.order.entity.Order;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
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
public interface OrderRepository extends JpaRepository<Order, UUID> {
    Optional<Order> findByOrderNumber(String orderNumber);
    Page<Order> findByUserId(UUID userId, Pageable pageable);
    Page<Order> findByStatus(OrderStatus status, Pageable pageable);
    Page<Order> findByUserIdAndStatus(UUID userId, OrderStatus status, Pageable pageable);

    @Query("""
            SELECT o FROM Order o
            WHERE o.userId = :userId
              AND (:keyword = '%' OR EXISTS (
                  SELECT item.id FROM OrderItem item
                  WHERE item.order = o
                    AND (
                        LOWER(item.itemNameSnapshot) LIKE :keyword
                        OR EXISTS (
                            SELECT component.id FROM OrderItemComponent component
                            WHERE component.orderItem = item
                              AND LOWER(component.productNameSnapshot) LIKE :keyword
                        )
                    )
              ))
              AND COALESCE(o.orderedAt >= :from, true)
              AND COALESCE(o.orderedAt < :toExclusive, true)
              AND COALESCE(o.totalAmount = :amount, true)
              AND COALESCE(o.totalAmount >= :minAmount, true)
              AND COALESCE(o.totalAmount <= :maxAmount, true)
              AND COALESCE(o.orderedAt < :cursor, true)
            ORDER BY o.orderedAt DESC
            """)
    List<Order> findMyOrders(
            @Param("userId") UUID userId,
            @Param("keyword") String keyword,
            @Param("from") LocalDateTime from,
            @Param("toExclusive") LocalDateTime toExclusive,
            @Param("amount") BigDecimal amount,
            @Param("minAmount") BigDecimal minAmount,
            @Param("maxAmount") BigDecimal maxAmount,
            @Param("cursor") LocalDateTime cursor,
            Pageable pageable);

    long countByOrderedAtGreaterThanEqualAndOrderedAtLessThan(LocalDateTime from, LocalDateTime to);

    @Query("""
            SELECT COUNT(DISTINCT o.userId) FROM Order o
            WHERE o.orderedAt >= :from AND o.orderedAt < :to
            """)
    long countDistinctCustomersBetween(
            @Param("from") LocalDateTime from,
            @Param("to") LocalDateTime to);

    @Query("""
            SELECT COALESCE(SUM(o.totalAmount), 0) FROM Order o
            WHERE EXISTS (
                SELECT p.id FROM Payment p
                WHERE p.order.id = o.id
                  AND p.paymentStatus = elin.le.giftly.common.enums.PaymentStatus.PAID
                  AND p.paidAt >= :from AND p.paidAt < :to
            )
            """)
    BigDecimal sumPaidOrderTotalsBetween(
            @Param("from") LocalDateTime from,
            @Param("to") LocalDateTime to);

    @Query("""
            SELECT COALESCE(SUM(o.subtotal), 0) FROM Order o
            WHERE EXISTS (
                SELECT p.id FROM Payment p
                WHERE p.order.id = o.id
                  AND p.paymentStatus = elin.le.giftly.common.enums.PaymentStatus.PAID
                  AND p.paidAt >= :from AND p.paidAt < :to
            )
            """)
    BigDecimal sumPaidOrderSubtotalsBetween(
            @Param("from") LocalDateTime from,
            @Param("to") LocalDateTime to);

    @Query("""
            SELECT COALESCE(SUM(o.totalAmount), 0) FROM Order o
            WHERE EXISTS (
                SELECT p.id FROM Payment p
                WHERE p.order.id = o.id
                  AND p.paymentStatus = elin.le.giftly.common.enums.PaymentStatus.PAID
            )
            """)
    BigDecimal sumPaidOrderTotals();

    List<Order> findTopByUserId(UUID userId, org.springframework.data.domain.Pageable pageable);

    @Query(value = """
            SELECT o FROM Order o
            WHERE o.userId = :userId AND o.orderedAt < :orderedAt
            ORDER BY o.orderedAt DESC
            """)
    List<Order> findByUserIdAndOrderedAtBefore(
            @Param("userId") UUID userId,
            @Param("orderedAt") LocalDateTime orderedAt,
            @Param("limit") int limit
    );
}
