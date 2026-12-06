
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

@RestController
@RequestMapping("/api/ra/reports")
public class RevenueAssuranceReportController {

    private final RevenueAssuranceReportService service;
    private final RevenueAssuranceExceptionService exceptionService;

    public RevenueAssuranceReportController(
            RevenueAssuranceReportService service,
            RevenueAssuranceExceptionService exceptionService) {

        this.service = service;
        this.exceptionService = exceptionService;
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
}

