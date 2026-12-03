package elin.le.giftly.admin.service;

import elin.le.giftly.admin.dto.AdminAnalyticsSummaryResponse;
import elin.le.giftly.admin.dto.AdminCustomerAnalyticsResponse;
import elin.le.giftly.admin.dto.AdminDailyRevenueResponse;
import elin.le.giftly.admin.dto.AdminProductPerformanceResponse;
import elin.le.giftly.admin.dto.AdminProductPerformanceResponse.ProductMetric;
import elin.le.giftly.admin.dto.AdminRevenueByCategoryResponse;
import elin.le.giftly.admin.dto.AdminRevenueByPaymentMethodResponse;
import elin.le.giftly.admin.dto.AdminRevenueComparisonResponse;
import elin.le.giftly.admin.dto.AdminRfmCustomerResponse;
import elin.le.giftly.common.enums.PaymentMethod;
import elin.le.giftly.common.enums.ProductStatus;
import elin.le.giftly.exception.model.BadRequestException;
import elin.le.giftly.order.repository.OrderItemRepository;
import elin.le.giftly.order.repository.OrderRepository;
import elin.le.giftly.payment.repository.PaymentRepository;
import elin.le.giftly.product.entity.Product;
import elin.le.giftly.product.entity.ProductVariant;
import elin.le.giftly.product.repository.ProductRepository;
import elin.le.giftly.product.repository.ProductViewEventRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.YearMonth;
import java.time.temporal.TemporalAdjusters;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class AdminAnalyticsService {

    private static final BigDecimal ZERO = BigDecimal.ZERO;

    private final PaymentRepository paymentRepository;
    private final OrderRepository orderRepository;
    private final OrderItemRepository orderItemRepository;
    private final ProductRepository productRepository;
    private final ProductViewEventRepository productViewEventRepository;

    @Transactional(readOnly = true)
    public AdminAnalyticsSummaryResponse getSummary(LocalDate from, LocalDate to) {
        DateRange range = resolveRange(from, to);
        LocalDateTime start = range.from().atStartOfDay();
        LocalDateTime endExclusive = range.to().plusDays(1).atStartOfDay();
        BigDecimal revenue = paymentRepository.sumPaidAmountBetween(start, endExclusive);
        if (revenue == null) {
            revenue = ZERO;
        }
        long paidOrderCount = paymentRepository.countDistinctPaidOrdersBetween(start, endExclusive);
        BigDecimal paidOrderTotals = orderRepository.sumPaidOrderTotalsBetween(start, endExclusive);
        if (paidOrderTotals == null) {
            paidOrderTotals = ZERO;
        }
        BigDecimal averageOrderValue = paidOrderCount == 0
                ? ZERO
                : paidOrderTotals.divide(BigDecimal.valueOf(paidOrderCount), 2, RoundingMode.HALF_UP);
        return new AdminAnalyticsSummaryResponse(
                range.from(),
                range.to(),
                revenue,
                averageOrderValue,
                paidOrderCount,
                orderRepository.countByOrderedAtGreaterThanEqualAndOrderedAtLessThan(start, endExclusive),
                orderRepository.countDistinctCustomersBetween(start, endExclusive)
        );
    }

    @Transactional(readOnly = true)
    public List<AdminDailyRevenueResponse> getDailyRevenue(LocalDate from, LocalDate to) {
        DateRange range = resolveRange(from, to);
        LocalDateTime start = range.from().atStartOfDay();
        LocalDateTime endExclusive = range.to().plusDays(1).atStartOfDay();
        Map<LocalDate, PaymentRepository.DailyRevenueProjection> revenuesByDate = new HashMap<>();
        paymentRepository.findDailyPaidRevenue(start, endExclusive)
                .forEach(row -> revenuesByDate.put(row.getRevenueDate(), row));

        return range.from().datesUntil(range.to().plusDays(1))
                .map(date -> {
                    PaymentRepository.DailyRevenueProjection row = revenuesByDate.get(date);
                    return row == null
                            ? new AdminDailyRevenueResponse(date, ZERO, 0, 0)
                            : new AdminDailyRevenueResponse(
                                    date, row.getRevenue(), row.getPaymentCount(), row.getPaidOrderCount());
                })
                .toList();
    }

    @Transactional(readOnly = true)
    public AdminRevenueComparisonResponse getRevenueComparison(String period) {
        PeriodRange ranges = resolvePeriod(period);
        BigDecimal revenue = paidRevenue(ranges.current());
        BigDecimal previousRevenue = paidRevenue(ranges.previous());
        long paidOrderCount = paymentRepository.countDistinctPaidOrdersBetween(
                ranges.current().from().atStartOfDay(), ranges.current().to().plusDays(1).atStartOfDay());
        LocalDateTime currentFrom = ranges.current().from().atStartOfDay();
        LocalDateTime currentTo = ranges.current().to().plusDays(1).atStartOfDay();
        BigDecimal orderTotals = orderRepository.sumPaidOrderTotalsBetween(
                currentFrom, currentTo);
        BigDecimal averageOrderValue = paidOrderCount == 0 ? ZERO
                : valueOrZero(orderTotals).divide(BigDecimal.valueOf(paidOrderCount), 2, RoundingMode.HALF_UP);
        BigDecimal netRevenue = valueOrZero(orderRepository.sumPaidOrderSubtotalsBetween(currentFrom, currentTo));

        CostTotals costs = paidCostTotals(ranges.current());
        BigDecimal coverage = costs.totalUnits() == 0 ? BigDecimal.valueOf(100)
                : percentage(costs.totalUnits() - costs.missingCostUnits(), costs.totalUnits());
        BigDecimal grossProfit = costs.missingCostUnits() == 0 ? netRevenue.subtract(costs.costOfGoodsSold()) : null;
        BigDecimal grossProfitMargin = grossProfit == null || netRevenue.compareTo(ZERO) == 0 ? null
                : grossProfit.multiply(BigDecimal.valueOf(100)).divide(netRevenue, 2, RoundingMode.HALF_UP);

        return new AdminRevenueComparisonResponse(
                period == null ? "MONTH" : period.toUpperCase(),
                ranges.current().from(), ranges.current().to(),
                ranges.previous().from(), ranges.previous().to(),
                revenue, previousRevenue, growth(revenue, previousRevenue),
                netRevenue, grossProfit, grossProfitMargin, coverage, averageOrderValue, paidOrderCount);
    }

    @Transactional(readOnly = true)
    public List<AdminRevenueByCategoryResponse> getRevenueByCategory(LocalDate from, LocalDate to) {
        DateRange range = resolveRange(from, to);
        Map<UUID, CategoryTotals> totalsByCategory = new HashMap<>();
        orderItemRepository.findPaidProductSales(range.from().atStartOfDay(), range.to().plusDays(1).atStartOfDay())
                .forEach(row -> totalsByCategory.compute(row.getCategoryId(), (id, current) -> current == null
                        ? new CategoryTotals(row.getCategoryName(), valueOrZero(row.getRevenue()), row.getUnitsSold())
                        : new CategoryTotals(current.name(), current.revenue().add(valueOrZero(row.getRevenue())),
                                current.unitsSold() + row.getUnitsSold())));
        return totalsByCategory.entrySet().stream()
                .map(entry -> new AdminRevenueByCategoryResponse(
                        entry.getKey(), entry.getValue().name(), entry.getValue().revenue(), entry.getValue().unitsSold()))
                .sorted(Comparator.comparing(AdminRevenueByCategoryResponse::revenue).reversed())
                .toList();
    }

    @Transactional(readOnly = true)
    public List<AdminRevenueByPaymentMethodResponse> getRevenueByPaymentMethod(LocalDate from, LocalDate to) {
        DateRange range = resolveRange(from, to);
        Map<PaymentMethod, AdminRevenueByPaymentMethodResponse> byMethod = paymentRepository.findPaidRevenueByPaymentMethodBetween(
                        range.from().atStartOfDay(), range.to().plusDays(1).atStartOfDay()).stream()
                .collect(Collectors.toMap(PaymentRepository.RevenueByPaymentMethodProjection::getPaymentMethod,
                        row -> new AdminRevenueByPaymentMethodResponse(
                                row.getPaymentMethod(), valueOrZero(row.getRevenue()), row.getPaymentCount(), row.getPaidOrderCount())));
        return java.util.Arrays.stream(PaymentMethod.values())
                .map(method -> byMethod.getOrDefault(method,
                        new AdminRevenueByPaymentMethodResponse(method, ZERO, 0, 0)))
                .toList();
    }

    @Transactional(readOnly = true)
    public AdminProductPerformanceResponse getProductPerformance(
            LocalDate from, LocalDate to, String sortBy, int limit) {
        DateRange range = resolveRange(from, to);
        if (limit < 1 || limit > 100) {
            throw new BadRequestException("limit must be between 1 and 100");
        }
        String sort = sortBy == null ? "REVENUE" : sortBy.toUpperCase();
        if (!Set.of("REVENUE", "UNITS_SOLD", "LOW_PERFORMING", "CONVERSION").contains(sort)) {
            throw new BadRequestException("sortBy must be REVENUE, UNITS_SOLD, LOW_PERFORMING or CONVERSION");
        }

        LocalDateTime start = range.from().atStartOfDay();
        LocalDateTime end = range.to().plusDays(1).atStartOfDay();
        Map<UUID, PaymentRepositoryPaidProduct> sales = orderItemRepository.findPaidProductSales(start, end).stream()
                .collect(Collectors.toMap(OrderItemRepository.ProductSalesProjection::getProductId,
                        row -> new PaymentRepositoryPaidProduct(
                                row.getUnitsSold(), valueOrZero(row.getRevenue()), row.getPaidOrderCount(),
                                row.getMissingCostUnits(), valueOrZero(row.getCostOfGoodsSold()))));

        Map<UUID, ProductMetric> metrics = new HashMap<>();
        BigDecimal inventoryValue = ZERO;
        long allStock = 0;
        long costedStock = 0;

        for (Product product : productRepository.findAll()) {
            if (product.getStatus() == ProductStatus.DISCONTINUED) {
                continue;
            }
            PaymentRepositoryPaidProduct productSales = sales.getOrDefault(product.getId(), PaymentRepositoryPaidProduct.EMPTY);
            int currentStock = 0;
            BigDecimal productInventoryValue = ZERO;
            long productCostedStock = 0;
            for (ProductVariant variant : product.getVariants()) {
                int stock = variant.getStockQuantity() == null ? 0 : variant.getStockQuantity();
                currentStock += stock;
                allStock += stock;
                if (variant.getCostPrice() != null) {
                    productInventoryValue = productInventoryValue.add(variant.getCostPrice().multiply(BigDecimal.valueOf(stock)));
                    productCostedStock += stock;
                }
            }
            inventoryValue = inventoryValue.add(productInventoryValue);
            costedStock += productCostedStock;

            long views = productViewEventRepository.countDistinctVisitors(product.getId(), range.from(), range.to());
            long converted = productViewEventRepository.countDistinctConvertedVisitors(
                    product.getId(), range.from(), range.to(), start, end);
            BigDecimal conversionRate = views == 0 ? null : percentage(converted, views);
            BigDecimal sellThrough = productSales.unitsSold() + currentStock == 0 ? ZERO
                    : percentage(productSales.unitsSold(), productSales.unitsSold() + currentStock);
            BigDecimal averageInventory = BigDecimal.valueOf(currentStock)
                    .add(BigDecimal.valueOf(productSales.unitsSold()).divide(BigDecimal.valueOf(2), 4, RoundingMode.HALF_UP));
            BigDecimal turnover = averageInventory.compareTo(ZERO) == 0 ? ZERO
                    : BigDecimal.valueOf(productSales.unitsSold()).divide(averageInventory, 4, RoundingMode.HALF_UP);
            BigDecimal productProfit = productSales.missingCostUnits() == 0
                    ? productSales.revenue().subtract(productSales.costOfGoodsSold()) : null;

            metrics.put(product.getId(), new ProductMetric(
                    product.getId(), product.getName(), product.getCategory().getId(), product.getCategory().getName(),
                    productSales.unitsSold(), productSales.paidOrderCount(), productSales.revenue(), productProfit,
                    conversionRate, views, converted, currentStock, productInventoryValue, turnover,
                    sellThrough, null, true));
        }

        List<ProductMetric> allProducts = new ArrayList<>(metrics.values());
        BigDecimal revenueMedian = median(allProducts.stream().map(ProductMetric::revenue).toList());
        BigDecimal unitsMedian = median(allProducts.stream().map(metric -> BigDecimal.valueOf(metric.unitsSold())).toList());
        List<ProductMetric> classified = allProducts.stream()
                .map(metric -> withSegment(metric, revenueMedian, unitsMedian))
                .sorted(productComparator(sort))
                .limit(limit)
                .toList();

        BigDecimal inventoryCoverage = allStock == 0 ? BigDecimal.valueOf(100) : percentage(costedStock, allStock);
        return new AdminProductPerformanceResponse(
                range.from(), range.to(), revenueMedian, unitsMedian, inventoryValue, inventoryCoverage, classified);
    }

    @Transactional(readOnly = true)
    public AdminCustomerAnalyticsResponse getCustomerAnalytics(LocalDate from, LocalDate to) {
        DateRange range = resolveRange(from, to);
        long rangeLength = range.from().datesUntil(range.to().plusDays(1)).count();
        DateRange previous = new DateRange(range.from().minusDays(rangeLength), range.from().minusDays(1));
        List<CustomerPurchase> history = customerPurchaseHistory();
        Map<UUID, CustomerLifetime> lifetime = customerLifetime(history);

        Set<UUID> currentBuyers = customersInRange(history, range);
        Set<UUID> previousBuyers = customersInRange(history, previous);
        long newCustomers = currentBuyers.stream().filter(id -> {
            LocalDate first = lifetime.get(id).firstPurchase().toLocalDate();
            return !first.isBefore(range.from()) && !first.isAfter(range.to());
        }).count();
        long retained = currentBuyers.stream().filter(previousBuyers::contains).count();
        BigDecimal averageClv = lifetime.isEmpty() ? ZERO
                : lifetime.values().stream().map(CustomerLifetime::monetary).reduce(ZERO, BigDecimal::add)
                        .divide(BigDecimal.valueOf(lifetime.size()), 2, RoundingMode.HALF_UP);
        long lifetimeOrderCount = lifetime.values().stream().mapToLong(CustomerLifetime::frequency).sum();
        BigDecimal purchaseFrequency = lifetime.isEmpty() ? ZERO
                : BigDecimal.valueOf(lifetimeOrderCount).divide(BigDecimal.valueOf(lifetime.size()), 2, RoundingMode.HALF_UP);
        BigDecimal retentionRate = previousBuyers.isEmpty() ? null : percentage(retained, previousBuyers.size());

        return new AdminCustomerAnalyticsResponse(
                range.from(), range.to(), newCustomers, currentBuyers.size() - newCustomers,
                previousBuyers.size(), retained, retentionRate, averageClv, purchaseFrequency);
    }

    @Transactional(readOnly = true)
    public List<AdminRfmCustomerResponse> getRfmCustomers(LocalDate asOf, int limit) {
        if (limit < 1 || limit > 500) {
            throw new BadRequestException("limit must be between 1 and 500");
        }
        LocalDate snapshotDate = asOf == null ? LocalDate.now() : asOf;
        Map<UUID, CustomerLifetime> lifetime = customerLifetime(customerPurchaseHistory());
        List<CustomerRfm> customers = lifetime.entrySet().stream()
                .map(entry -> {
                    CustomerLifetime stats = entry.getValue();
                    long recency = Math.max(0, java.time.temporal.ChronoUnit.DAYS.between(
                            stats.lastPurchase().toLocalDate(), snapshotDate));
                    return new CustomerRfm(entry.getKey(), stats.lastPurchase(), recency,
                            stats.frequency(), stats.monetary());
                }).toList();

        List<BigDecimal> recencies = customers.stream().map(customer -> BigDecimal.valueOf(customer.recencyDays())).toList();
        List<BigDecimal> frequencies = customers.stream().map(customer -> BigDecimal.valueOf(customer.frequency())).toList();
        List<BigDecimal> monetaries = customers.stream().map(CustomerRfm::monetary).toList();

        return customers.stream()
                .map(customer -> {
                    int r = score(recencies, BigDecimal.valueOf(customer.recencyDays()), false);
                    int f = score(frequencies, BigDecimal.valueOf(customer.frequency()), true);
                    int m = score(monetaries, customer.monetary(), true);
                    return new AdminRfmCustomerResponse(customer.customerId(), customer.lastPurchase(),
                            customer.recencyDays(), customer.frequency(), customer.monetary(), r, f, m,
                            segment(r, f, m));
                })
                .sorted(Comparator.comparing(AdminRfmCustomerResponse::monetary).reversed())
                .limit(limit)
                .toList();
    }

    private BigDecimal paidRevenue(DateRange range) {
        return valueOrZero(paymentRepository.sumPaidAmountBetween(
                range.from().atStartOfDay(), range.to().plusDays(1).atStartOfDay()));
    }

    private CostTotals paidCostTotals(DateRange range) {
        LocalDateTime start = range.from().atStartOfDay();
        LocalDateTime end = range.to().plusDays(1).atStartOfDay();
        OrderItemRepository.CostSummaryProjection products = orderItemRepository.findPaidProductCostSummary(start, end);
        OrderItemRepository.CostSummaryProjection components = orderItemRepository.findPaidComponentCostSummary(start, end);
        long totalUnits = valueOrZero(products == null ? null : products.getTotalUnits())
                + valueOrZero(components == null ? null : components.getTotalUnits());
        long missing = valueOrZero(products == null ? null : products.getMissingCostUnits())
                + valueOrZero(components == null ? null : components.getMissingCostUnits());
        BigDecimal cogs = valueOrZero(products == null ? null : products.getCostOfGoodsSold())
                .add(valueOrZero(components == null ? null : components.getCostOfGoodsSold()));
        return new CostTotals(totalUnits, missing, cogs);
    }

    private List<CustomerPurchase> customerPurchaseHistory() {
        return paymentRepository.findPaidCustomerOrderHistory().stream()
                .filter(row -> row.getPaidAt() != null)
                .map(row -> new CustomerPurchase(row.getUserId(), row.getOrderId(), row.getPaidAt(), valueOrZero(row.getOrderTotal())))
                .toList();
    }

    private Map<UUID, CustomerLifetime> customerLifetime(List<CustomerPurchase> history) {
        Map<UUID, CustomerLifetime> lifetime = new HashMap<>();
        for (CustomerPurchase purchase : history) {
            lifetime.compute(purchase.userId(), (id, current) -> current == null
                    ? new CustomerLifetime(purchase.paidAt(), purchase.paidAt(), 1, purchase.orderTotal())
                    : new CustomerLifetime(
                            purchase.paidAt().isBefore(current.firstPurchase()) ? purchase.paidAt() : current.firstPurchase(),
                            purchase.paidAt().isAfter(current.lastPurchase()) ? purchase.paidAt() : current.lastPurchase(),
                            current.frequency() + 1, current.monetary().add(purchase.orderTotal())));
        }
        return lifetime;
    }

    private Set<UUID> customersInRange(List<CustomerPurchase> history, DateRange range) {
        return history.stream()
                .filter(purchase -> !purchase.paidAt().toLocalDate().isBefore(range.from())
                        && !purchase.paidAt().toLocalDate().isAfter(range.to()))
                .map(CustomerPurchase::userId)
                .collect(Collectors.toCollection(HashSet::new));
    }

    private ProductMetric withSegment(ProductMetric metric, BigDecimal revenueMedian, BigDecimal unitsMedian) {
        String segment;
        if (metric.revenue().compareTo(ZERO) == 0 && metric.unitsSold() == 0) {
            segment = "UNDERPERFORMERS";
        } else {
            boolean highRevenue = metric.revenue().compareTo(revenueMedian) >= 0;
            boolean highUnits = BigDecimal.valueOf(metric.unitsSold()).compareTo(unitsMedian) >= 0;
            segment = highRevenue
                    ? (highUnits ? "STARS" : "PREMIUM")
                    : (highUnits ? "POTENTIAL" : "UNDERPERFORMERS");
        }
        return new ProductMetric(metric.productId(), metric.productName(), metric.categoryId(), metric.categoryName(),
                metric.unitsSold(), metric.paidOrderCount(), metric.revenue(), metric.grossProfit(),
                metric.conversionRatePercent(), metric.uniqueVisitors(), metric.convertedVisitors(),
                metric.currentStock(), metric.inventoryValue(), metric.stockTurnoverRate(), metric.sellThroughRate(),
                segment, metric.inventoryMetricsEstimated());
    }

    private Comparator<ProductMetric> productComparator(String sort) {
        return switch (sort) {
            case "UNITS_SOLD" -> Comparator.comparingLong(ProductMetric::unitsSold).reversed()
                    .thenComparing(ProductMetric::revenue, Comparator.reverseOrder());
            case "LOW_PERFORMING" -> Comparator.comparing(ProductMetric::revenue)
                    .thenComparingLong(ProductMetric::unitsSold);
            case "CONVERSION" -> Comparator.comparing(ProductMetric::conversionRatePercent,
                    Comparator.nullsLast(Comparator.reverseOrder()));
            default -> Comparator.comparing(ProductMetric::revenue, Comparator.reverseOrder())
                    .thenComparing(Comparator.comparingLong(ProductMetric::unitsSold).reversed());
        };
    }

    private BigDecimal median(List<BigDecimal> values) {
        if (values.isEmpty()) return ZERO;
        List<BigDecimal> sorted = values.stream().sorted().toList();
        int middle = sorted.size() / 2;
        if (sorted.size() % 2 == 1) return sorted.get(middle);
        return sorted.get(middle - 1).add(sorted.get(middle)).divide(BigDecimal.valueOf(2), 2, RoundingMode.HALF_UP);
    }

    private int score(List<BigDecimal> values, BigDecimal target, boolean higherIsBetter) {
        if (values.isEmpty()) return 1;
        long less = values.stream().filter(value -> value.compareTo(target) < 0).count();
        long equal = values.stream().filter(value -> value.compareTo(target) == 0).count();
        double percentile = (less + equal / 2.0) / values.size();
        int ascendingScore = Math.min(5, Math.max(1, (int) Math.ceil(percentile * 5)));
        return higherIsBetter ? ascendingScore : 6 - ascendingScore;
    }

    private String segment(int recency, int frequency, int monetary) {
        if (recency >= 4 && frequency >= 4 && monetary >= 4) return "CHAMPIONS";
        if (frequency >= 4 && recency >= 3) return "LOYAL_CUSTOMERS";
        if (frequency >= 3 && recency <= 2) return "AT_RISK";
        if (recency <= 2 && frequency <= 2) return "LOST_CUSTOMERS";
        return "POTENTIAL";
    }

    private BigDecimal growth(BigDecimal current, BigDecimal previous) {
        if (previous.compareTo(ZERO) == 0) return current.compareTo(ZERO) == 0 ? ZERO : null;
        return current.subtract(previous).multiply(BigDecimal.valueOf(100))
                .divide(previous, 2, RoundingMode.HALF_UP);
    }

    private BigDecimal percentage(long numerator, long denominator) {
        if (denominator == 0) return ZERO;
        return BigDecimal.valueOf(numerator).multiply(BigDecimal.valueOf(100))
                .divide(BigDecimal.valueOf(denominator), 2, RoundingMode.HALF_UP);
    }

    private BigDecimal valueOrZero(BigDecimal value) {
        return value == null ? ZERO : value;
    }

    private long valueOrZero(Long value) {
        return value == null ? 0 : value;
    }

    private PeriodRange resolvePeriod(String period) {
        String normalized = period == null ? "MONTH" : period.toUpperCase();
        LocalDate today = LocalDate.now();
        return switch (normalized) {
            case "DAY" -> new PeriodRange(new DateRange(today, today),
                    new DateRange(today.minusWeeks(1), today.minusWeeks(1)));
            case "WEEK" -> {
                LocalDate start = today.with(TemporalAdjusters.previousOrSame(java.time.DayOfWeek.MONDAY));
                yield new PeriodRange(new DateRange(start, today), new DateRange(start.minusWeeks(1), today.minusWeeks(1)));
            }
            case "MONTH" -> {
                LocalDate start = today.withDayOfMonth(1);
                YearMonth previousMonth = YearMonth.from(today).minusMonths(1);
                LocalDate previousEnd = previousMonth.atDay(Math.min(today.getDayOfMonth(), previousMonth.lengthOfMonth()));
                yield new PeriodRange(new DateRange(start, today), new DateRange(previousMonth.atDay(1), previousEnd));
            }
            case "YEAR" -> {
                LocalDate start = today.withDayOfYear(1);
                LocalDate previousEnd = today.minusYears(1);
                yield new PeriodRange(new DateRange(start, today), new DateRange(previousEnd.withDayOfYear(1), previousEnd));
            }
            default -> throw new BadRequestException("period must be DAY, WEEK, MONTH or YEAR");
        };
    }

    private DateRange resolveRange(LocalDate from, LocalDate to) {
        LocalDate today = LocalDate.now();
        LocalDate end = to == null ? today : to;
        LocalDate start = from == null ? end.minusDays(29) : from;
        if (start.isAfter(end)) {
            throw new BadRequestException("from must be earlier than or equal to to");
        }
        return new DateRange(start, end);
    }

    private record PeriodRange(DateRange current, DateRange previous) {}
    private record DateRange(LocalDate from, LocalDate to) {}
    private record CostTotals(long totalUnits, long missingCostUnits, BigDecimal costOfGoodsSold) {}
    private record CategoryTotals(String name, BigDecimal revenue, long unitsSold) {}
    private record PaymentRepositoryPaidProduct(
            long unitsSold, BigDecimal revenue, long paidOrderCount, long missingCostUnits, BigDecimal costOfGoodsSold) {
        private static final PaymentRepositoryPaidProduct EMPTY =
                new PaymentRepositoryPaidProduct(0, ZERO, 0, 0, ZERO);
    }
    private record CustomerPurchase(UUID userId, UUID orderId, LocalDateTime paidAt, BigDecimal orderTotal) {}
    private record CustomerLifetime(LocalDateTime firstPurchase, LocalDateTime lastPurchase,
                                    long frequency, BigDecimal monetary) {}
    private record CustomerRfm(UUID customerId, LocalDateTime lastPurchase, long recencyDays,
                               long frequency, BigDecimal monetary) {}
}