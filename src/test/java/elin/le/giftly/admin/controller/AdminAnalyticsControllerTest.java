package elin.le.giftly.admin.controller;

import elin.le.giftly.admin.service.AdminAnalyticsService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.mockito.Mockito.verify;

@ExtendWith(MockitoExtension.class)
class AdminAnalyticsControllerTest {

    @Mock
    private AdminAnalyticsService service;
    @InjectMocks
    private AdminAnalyticsController controller;

    @Test
    void forwardsAnalyticsFiltersAndDefaultsToService() {
        LocalDate from = LocalDate.of(2026, 12, 1);
        LocalDate to = LocalDate.of(2026, 12, 8);

        assertNotNull(controller.getOverview(from, to));
        assertNotNull(controller.getDailyRevenue(from, to));
        assertNotNull(controller.getRevenueComparison("WEEK"));
        assertNotNull(controller.getRevenueByCategory(from, to));
        assertNotNull(controller.getRevenueByPaymentMethod(from, to));
        assertNotNull(controller.getProductPerformance(from, to, "CONVERSION", 7));
        assertNotNull(controller.getCustomerAnalytics(from, to));
        assertNotNull(controller.getRfmCustomers(to, 25));

        verify(service).getSummary(from, to);
        verify(service).getDailyRevenue(from, to);
        verify(service).getRevenueComparison("WEEK");
        verify(service).getRevenueByCategory(from, to);
        verify(service).getRevenueByPaymentMethod(from, to);
        verify(service).getProductPerformance(from, to, "CONVERSION", 7);
        verify(service).getCustomerAnalytics(from, to);
        verify(service).getRfmCustomers(to, 25);
    }
}