
package za.co.miniintellirevenue.controller;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import za.co.miniintellirevenue.service.RevenueAssuranceReportService;

@RestController
@RequestMapping("/api/ra/reports")
public class RevenueAssuranceReportController {

    private final RevenueAssuranceReportService service;

    public RevenueAssuranceReportController(
            RevenueAssuranceReportService service) {
        this.service = service;
    }

    @GetMapping("/summary")
    public RevenueAssuranceReportService.Summary summary() {
        return service.summary();
    }
}
