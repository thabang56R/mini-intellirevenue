package za.co.miniintellirevenue.controller;
import za.co.miniintellirevenue.service.*;import za.co.miniintellirevenue.entity.*;import za.co.miniintellirevenue.dto.Requests;import org.springframework.web.bind.annotation.*;import java.time.LocalDate;import java.util.*;
@RestController public class PhaseOneController {
 private final PriceService prices;private final PriceValidationService validation;private final PricingEngineService engine;private final RecomputeService recompute;private final GlCompletenessService gl;
 public PhaseOneController(PriceService p,PriceValidationService v,PricingEngineService e,RecomputeService r,GlCompletenessService g){prices=p;validation=v;engine=e;recompute=r;gl=g;}
 @PostMapping("/api/prices") public PriceConfig create(@jakarta.validation.Valid @RequestBody PriceConfig p){return prices.create(p);}
 @GetMapping("/api/prices") public List<PriceConfig> active(){return prices.active();}
 @GetMapping("/api/prices/{product}") public PriceConfig date(@PathVariable Product product,@RequestParam LocalDate date){return prices.onDate(product,date);}
 @PutMapping("/api/prices/{id}") public PriceConfig revise(@PathVariable Long id,@jakarta.validation.Valid @RequestBody PriceConfig p){return prices.revise(id,p);}
 @PostMapping("/api/prices/validate") public List<PriceValidationService.RuleResult> validate(@RequestBody PriceConfig p){return validation.validate(p);}
 @PostMapping("/api/pricing/calculate") public ChargeRecord calculate(@jakarta.validation.Valid @RequestBody Requests.Calculate r){return engine.calculate(r);}
 @PostMapping("/api/recompute/run") public Map<String,Object> run(){return recompute.run();}
 @GetMapping("/api/recompute/results") public List<RecomputeResult> leaks(){return recompute.leaks();}
 @GetMapping("/api/recompute/summary") public Map<String,Object> summary(){return recompute.summary();}
 @GetMapping("/api/gl/check") public List<GlCompletenessService.GlCheck> gl(){return gl.check();}
}
