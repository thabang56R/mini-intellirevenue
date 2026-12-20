package za.co.miniintellirevenue.controller;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import za.co.miniintellirevenue.entity.Product;
import za.co.miniintellirevenue.service.MlThresholdDiagnosticService;

@RestController
@RequestMapping("/api/ml/diagnostics")
public class MlThresholdDiagnosticController {

    private final MlThresholdDiagnosticService diagnostics;

    public MlThresholdDiagnosticController(
            MlThresholdDiagnosticService diagnostics
    ) {
        this.diagnostics = diagnostics;
    }

    @GetMapping("/thresholds")
    public MlThresholdDiagnosticService.DiagnosticReport thresholds(
            @RequestParam Product product
    ) {
        return diagnostics.evaluate(product);
    }
}