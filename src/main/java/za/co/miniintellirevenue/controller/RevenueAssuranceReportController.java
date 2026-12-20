
package za.co.miniintellirevenue.controller;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.http.HttpStatus;

import za.co.miniintellirevenue.entity.Product;
import za.co.miniintellirevenue.service.RevenueAssuranceExceptionService;
import za.co.miniintellirevenue.service.RevenueAssuranceReportService;
import za.co.miniintellirevenue.service.RevenueAssuranceAnalyticsService;

@RestController
@RequestMapping("/api/ra/reports")
public class RevenueAssuranceReportController {

    private final RevenueAssuranceReportService service;
    private final RevenueAssuranceExceptionService exceptionService;
    private final RevenueAssuranceAnalyticsService analyticsService;
    private final za.co.miniintellirevenue.service.RevenueAssuranceKpiService kpiService;
    private final za.co.miniintellirevenue.service.RevenueAssuranceHistoryAnalyticsService historyAnalyticsService;

    public RevenueAssuranceReportController(
            RevenueAssuranceReportService service,
            RevenueAssuranceExceptionService exceptionService,
            RevenueAssuranceAnalyticsService analyticsService,
            za.co.miniintellirevenue.service.RevenueAssuranceHistoryAnalyticsService historyAnalyticsService,
            za.co.miniintellirevenue.service.RevenueAssuranceKpiService kpiService) {

        this.service = service;
        this.exceptionService = exceptionService;
        this.analyticsService = analyticsService;
        this.historyAnalyticsService = historyAnalyticsService;
        this.kpiService = kpiService;
    }

    @GetMapping("/summary")
    public RevenueAssuranceReportService.Summary summary() {
        return service.summary();
    }

    @GetMapping("/exceptions")
    public RevenueAssuranceExceptionService.ExceptionReport exceptions(
            @RequestParam(required = false) String status,
            @RequestParam(required = false) Product product) {

        try {
            return exceptionService.findExceptions(status, product);
        } catch (IllegalArgumentException ex) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    ex.getMessage(),
                    ex
            );
        }
    }

    @GetMapping("/analytics/products")
    public java.util.List<RevenueAssuranceAnalyticsService.ProductExposure>
            productAnalytics() {
        return analyticsService.products();
    }

    @GetMapping("/analytics/trends")
    public java.util.List<RevenueAssuranceAnalyticsService.DailyLeakage>
            trendAnalytics() {
        return analyticsService.trends();
    }

    @GetMapping("/analytics/history")
    public java.util.List<
            za.co.miniintellirevenue.service.RevenueAssuranceHistoryAnalyticsService.HistoricalObservation>
            historicalAnalytics() {
        return historyAnalyticsService.observations();
    }

    @GetMapping("/kpis")
    public za.co.miniintellirevenue.service.RevenueAssuranceKpiService.KpiSummary
            kpis() {
        return kpiService.summary();
    }
}
