package za.co.miniintellirevenue.controller;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;

import za.co.miniintellirevenue.service.RevenueAssuranceAnalyticsService;
import za.co.miniintellirevenue.service.RevenueAssuranceExceptionService;
import za.co.miniintellirevenue.service.RevenueAssuranceReportService;

import java.lang.reflect.Method;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class RevenueAssuranceAnalyticsControllerTest {

    private RevenueAssuranceReportService reportService;
    private RevenueAssuranceExceptionService exceptionService;
    private RevenueAssuranceAnalyticsService analyticsService;
    private RevenueAssuranceReportController controller;

    @BeforeEach
    void setUp() {
        reportService = mock(RevenueAssuranceReportService.class);
        exceptionService = mock(RevenueAssuranceExceptionService.class);
        analyticsService = mock(RevenueAssuranceAnalyticsService.class);

        controller = new RevenueAssuranceReportController(
                reportService,
                exceptionService,
                analyticsService,
                mock(za.co.miniintellirevenue.service.RevenueAssuranceHistoryAnalyticsService.class), mock(za.co.miniintellirevenue.service.RevenueAssuranceKpiService.class)
        );
    }

    @Test
    void productEndpointDelegatesToAnalyticsService() {
        var expected = List.of(
                new RevenueAssuranceAnalyticsService.ProductExposure(
                        "SAVINGS", 31, 2, 0,
                        new java.math.BigDecimal("6.00"),
                        java.math.BigDecimal.ZERO,
                        new java.math.BigDecimal("6.00")
                )
        );

        when(analyticsService.products()).thenReturn(expected);

        assertSame(expected, controller.productAnalytics());
        verify(analyticsService).products();
        verifyNoInteractions(reportService, exceptionService);
    }

    @Test
    void trendEndpointDelegatesToAnalyticsService() {
        var expected = List.of(
                new RevenueAssuranceAnalyticsService.DailyLeakage(
                        java.time.LocalDate.of(2026, 12, 6),
                        5, 0,
                        new java.math.BigDecimal("15.00"),
                        java.math.BigDecimal.ZERO,
                        new java.math.BigDecimal("15.00")
                )
        );

        when(analyticsService.trends()).thenReturn(expected);

        assertSame(expected, controller.trendAnalytics());
        verify(analyticsService).trends();
        verifyNoInteractions(reportService, exceptionService);
    }

    @Test
    void existingSummaryEndpointStillDelegates() {
        controller.summary();

        verify(reportService).summary();
        verifyNoInteractions(analyticsService,
                mock(za.co.miniintellirevenue.service.RevenueAssuranceHistoryAnalyticsService.class)
        );
    }

    @Test
    void existingExceptionEndpointStillDelegates() {
        controller.exceptions(null, null);

        verify(exceptionService).findExceptions(null, null);
        verifyNoInteractions(analyticsService,
                mock(za.co.miniintellirevenue.service.RevenueAssuranceHistoryAnalyticsService.class)
        );
    }

    @Test
    void analyticsEndpointsHaveCorrectMappings()
            throws Exception {

        RequestMapping base = RevenueAssuranceReportController.class
                .getAnnotation(RequestMapping.class);

        assertNotNull(base);
        assertArrayEquals(
                new String[]{"/api/ra/reports"},
                base.value()
        );

        assertMapping(
                "productAnalytics",
                "/analytics/products"
        );

        assertMapping(
                "trendAnalytics",
                "/analytics/trends"
        );
    }

    private void assertMapping(
            String methodName,
            String expectedPath) throws Exception {

        Method method = RevenueAssuranceReportController.class
                .getMethod(methodName);

        GetMapping mapping = method.getAnnotation(GetMapping.class);

        assertNotNull(mapping);
        assertArrayEquals(
                new String[]{expectedPath},
                mapping.value()
        );
    }

    @Test
    void historyEndpointDelegatesToHistoryService() {
        var historyService = mock(
                za.co.miniintellirevenue.service.RevenueAssuranceHistoryAnalyticsService.class
        );

        var historyController = new RevenueAssuranceReportController(
                reportService,
                exceptionService,
                analyticsService,
                historyService, mock(za.co.miniintellirevenue.service.RevenueAssuranceKpiService.class)
        );

        var expected = java.util.List.of(
                new za.co.miniintellirevenue.service.RevenueAssuranceHistoryAnalyticsService.HistoricalObservation(
                        java.time.LocalDate.of(2026, 12, 17),
                        "SAVINGS",
                        3, 1, 1, 1, 0,
                        new java.math.BigDecimal("15.00"),
                        new java.math.BigDecimal("5.00"),
                        new java.math.BigDecimal("10.00")
                )
        );

        when(historyService.observations()).thenReturn(expected);

        assertSame(expected, historyController.historicalAnalytics());

        verify(historyService).observations();
        verifyNoInteractions(
                reportService,
                exceptionService,
                analyticsService
        );
    }

    @Test
    void historyEndpointHasCorrectMapping() throws Exception {
        Method method = RevenueAssuranceReportController.class
                .getMethod("historicalAnalytics");

        GetMapping mapping = method.getAnnotation(GetMapping.class);

        assertNotNull(mapping);
        assertArrayEquals(
                new String[]{"/analytics/history"},
                mapping.value()
        );
    }

    @Test
    void kpiEndpointDelegatesToKpiService() {

        var kpiService = mock(
                za.co.miniintellirevenue.service.RevenueAssuranceKpiService.class
        );

        var kpiController = new RevenueAssuranceReportController(
                reportService,
                exceptionService,
                analyticsService,
                mock(za.co.miniintellirevenue.service.RevenueAssuranceHistoryAnalyticsService.class),
                kpiService
        );

        var expected =
                new za.co.miniintellirevenue.service.RevenueAssuranceKpiService.KpiSummary(
                        100, 93, 5, 0, 2,
                        new java.math.BigDecimal("93.00"),
                        new java.math.BigDecimal("5.00"),
                        new java.math.BigDecimal("0.00"),
                        new java.math.BigDecimal("2.00"),
                        new java.math.BigDecimal("15.00"),
                        java.math.BigDecimal.ZERO,
                        new java.math.BigDecimal("15.00"),
                        0, 0, 1,
                        new java.math.BigDecimal("100.00")
                );

        when(kpiService.summary()).thenReturn(expected);

        assertSame(expected, kpiController.kpis());

        verify(kpiService).summary();
        verifyNoInteractions(
                reportService,
                exceptionService,
                analyticsService
        );
    }

    @Test
    void kpiEndpointHasCorrectMapping() throws Exception {

        Method method = RevenueAssuranceReportController.class
                .getMethod("kpis");

        GetMapping mapping = method.getAnnotation(GetMapping.class);

        assertNotNull(mapping);

        assertArrayEquals(
                new String[]{"/kpis"},
                mapping.value()
        );
    }}