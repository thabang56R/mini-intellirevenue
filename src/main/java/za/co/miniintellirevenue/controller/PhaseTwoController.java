package za.co.miniintellirevenue.controller;
import za.co.miniintellirevenue.entity.*;import za.co.miniintellirevenue.repository.*;import za.co.miniintellirevenue.service.*;import za.co.miniintellirevenue.dto.Requests;import org.springframework.web.bind.annotation.*;import java.util.*;
@RestController @RequestMapping("/api/ml") public class PhaseTwoController {
 private final CustomerPricingDataRepository data;private final MlTrainingService training;private final PriceOptimizationService optimizer;
 public PhaseTwoController(CustomerPricingDataRepository d,MlTrainingService t,PriceOptimizationService o){data=d;training=t;optimizer=o;}
 @GetMapping("/data") public List<CustomerPricingData> data(){return data.findAll();}
 @PostMapping("/data") public CustomerPricingData add(@RequestBody CustomerPricingData d){d.id=null;return data.save(d);}
 @PostMapping("/train") public Map<String,Object> train(@RequestParam Product product){MlModelSnapshot s=training.train(product);return Map.of("weights",List.of(s.w0,s.w1,s.w2,s.w3,s.w4),"accuracy",s.accuracy,"precision",s.precision,"recall",s.recall,"confusionMatrix",Map.of("truePositive",s.tp,"trueNegative",s.tn,"falsePositive",s.fp,"falseNegative",s.fn),"trainingCount",s.trainingCount,"testCount",s.testCount,"interpretation",s.w1>0?"Price coefficient positive: higher fees associated with higher modelled churn":"Price coefficient non-positive; investigate data and fit");}
 @GetMapping("/model") public MlModelSnapshot model(@RequestParam Product product){return training.latest(product);}
 @PostMapping("/elasticity") public Map<String,Object> elasticity(@jakarta.validation.Valid @RequestBody Requests.ProductRequest r){return optimizer.elasticity(r.product());}
 @PostMapping("/optimal-price") public Map<String,Object> optimal(@jakarta.validation.Valid @RequestBody Requests.ProductRequest r){return optimizer.optimal(r.product());}
 @PostMapping("/what-if") public Map<String,Object> whatIf(@jakarta.validation.Valid @RequestBody Requests.WhatIf r){return optimizer.whatIf(r.product(),r.newPrice());}
}
