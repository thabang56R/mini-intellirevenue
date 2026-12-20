package za.co.miniintellirevenue.controller;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import za.co.miniintellirevenue.entity.Product;
import za.co.miniintellirevenue.service.MlIndependentEvaluationService;

@RestController
@RequestMapping("/api/ml/diagnostics")
public class MlIndependentEvaluationController {

    private final MlIndependentEvaluationService evaluation;

    public MlIndependentEvaluationController(
            MlIndependentEvaluationService evaluation
    ) {
        this.evaluation = evaluation;
    }

    @GetMapping("/independent-evaluation")
    public MlIndependentEvaluationService.EvaluationReport evaluate(
            @RequestParam Product product
    ) {
        return evaluation.evaluate(product);
    }
}