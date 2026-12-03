package elin.le.giftly.admin.controller;

import elin.le.giftly.admin.dto.AdminAnalyticsSummaryResponse;
import elin.le.giftly.admin.dto.AdminCustomerAnalyticsResponse;
import elin.le.giftly.admin.dto.AdminDailyRevenueResponse;
import elin.le.giftly.admin.dto.AdminProductPerformanceResponse;
import elin.le.giftly.admin.dto.AdminRevenueByCategoryResponse;
import elin.le.giftly.admin.dto.AdminRevenueByPaymentMethodResponse;
import elin.le.giftly.admin.dto.AdminRevenueComparisonResponse;
import elin.le.giftly.admin.dto.AdminRfmCustomerResponse;
import elin.le.giftly.admin.service.AdminAnalyticsService;
import elin.le.giftly.common.dto.ApiResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;
import java.util.List;

@RestController
@RequestMapping("/api/admin/analytics")
@RequiredArgsConstructor
@PreAuthorize("hasRole('ADMIN')")
@Tag(name = "Admin - Analytics", description = "Sales and revenue analytics for administrators")
@SecurityRequirement(name = "Bearer Authentication")
public class AdminAnalyticsController {

    private final AdminAnalyticsService adminAnalyticsService;

    @GetMapping("/overview")
    @Operation(summary = "Get revenue, average order value and order metrics")
    public ResponseEntity<ApiResponse<AdminAnalyticsSummaryResponse>> getOverview(
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to) {
        return ResponseEntity.ok(ApiResponse.success(adminAnalyticsService.getSummary(from, to)));
    }

    @GetMapping("/revenue/daily")
    @Operation(summary = "Get daily paid revenue time series")
    public ResponseEntity<ApiResponse<List<AdminDailyRevenueResponse>>> getDailyRevenue(
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to) {
        return ResponseEntity.ok(ApiResponse.success(adminAnalyticsService.getDailyRevenue(from, to)));
    }

    @GetMapping("/revenue/comparison")
    @Operation(summary = "Compare revenue with the previous matching period")
    public ResponseEntity<ApiResponse<AdminRevenueComparisonResponse>> getRevenueComparison(
            @RequestParam(defaultValue = "MONTH") String period) {
        return ResponseEntity.ok(ApiResponse.success(adminAnalyticsService.getRevenueComparison(period)));
    }

    @GetMapping("/revenue/by-category")
    @Operation(summary = "Get paid product revenue grouped by category")
    public ResponseEntity<ApiResponse<List<AdminRevenueByCategoryResponse>>> getRevenueByCategory(
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to) {
        return ResponseEntity.ok(ApiResponse.success(adminAnalyticsService.getRevenueByCategory(from, to)));
    }

    @GetMapping("/revenue/by-payment-method")
    @Operation(summary = "Get paid revenue grouped by payment method")
    public ResponseEntity<ApiResponse<List<AdminRevenueByPaymentMethodResponse>>> getRevenueByPaymentMethod(
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to) {
        return ResponseEntity.ok(ApiResponse.success(adminAnalyticsService.getRevenueByPaymentMethod(from, to)));
    }

    @GetMapping("/products/performance")
    @Operation(summary = "Get product sales, conversion, inventory and performance matrix")
    public ResponseEntity<ApiResponse<AdminProductPerformanceResponse>> getProductPerformance(
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to,
            @RequestParam(required = false) String sortBy,
            @RequestParam(defaultValue = "20") int limit) {
        return ResponseEntity.ok(ApiResponse.success(
                adminAnalyticsService.getProductPerformance(from, to, sortBy, limit)));
    }

    @GetMapping("/customers/summary")
    @Operation(summary = "Get customer new/returning, retention and lifetime metrics")
    public ResponseEntity<ApiResponse<AdminCustomerAnalyticsResponse>> getCustomerAnalytics(
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to) {
        return ResponseEntity.ok(ApiResponse.success(adminAnalyticsService.getCustomerAnalytics(from, to)));
    }

    @GetMapping("/customers/rfm")
    @Operation(summary = "Get customer RFM scores and segments")
    public ResponseEntity<ApiResponse<List<AdminRfmCustomerResponse>>> getRfmCustomers(
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate asOf,
            @RequestParam(defaultValue = "100") int limit) {
        return ResponseEntity.ok(ApiResponse.success(adminAnalyticsService.getRfmCustomers(asOf, limit)));
    }
}