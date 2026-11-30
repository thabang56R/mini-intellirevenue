package za.co.miniintellirevenue.service;
import za.co.miniintellirevenue.entity.*;import za.co.miniintellirevenue.repository.*;import org.springframework.stereotype.Service;import org.springframework.transaction.annotation.Transactional;import java.math.BigDecimal;import java.util.*;import java.util.stream.Collectors;
@Service public class RecomputeService {
 private final ChargeRecordRepository charges;private final RecomputeResultRepository results;private final PricingEngineService engine;
 public RecomputeService(ChargeRecordRepository c,RecomputeResultRepository r,PricingEngineService e){charges=c;results=r;engine=e;}
 @Transactional public Map<String,Object> run(){results.deleteAllInBatch();int leaks=0,missing=0,passes=0;for(ChargeRecord c:charges.findAll()){
 RecomputeResult r=new RecomputeResult();r.chargeRecordId=c.id;r.product=c.product;r.glCode=c.glCode;r.actualCharged=c.actualCharged;
 try {r.expectedCharge=engine.expected(c.product,c.amount,c.transactionDate);r.leakAmount=c.actualCharged==null?BigDecimal.ZERO:r.expectedCharge.subtract(c.actualCharged);r.status=c.actualCharged==null?"MISSING_ACTUAL":r.leakAmount.signum()==0?"PASS":"LEAK";r.reason=r.status.equals("LEAK")?"Expected charge differs from actual":"";}
 catch(IllegalArgumentException ex){r.expectedCharge=c.expectedCharge;r.leakAmount=BigDecimal.ZERO;r.status="NO_VALID_PRICE";r.reason=ex.getMessage();}
 c.status=r.status;charges.save(c);results.save(r);if(r.status.equals("LEAK"))leaks++;else if(r.status.equals("PASS"))passes++;else missing++;}
 return Map.of("leaks",leaks,"passes",passes,"exceptions",missing,"processed",leaks+passes+missing);}
 public List<RecomputeResult> leaks(){return results.findByStatus("LEAK");}
 public Map<String,Object> summary(){List<RecomputeResult> all=results.findAll();List<RecomputeResult> leaks=all.stream().filter(r->"LEAK".equals(r.status)).toList();BigDecimal total=leaks.stream().map(r->r.leakAmount).reduce(BigDecimal.ZERO,BigDecimal::add);
 Map<String,BigDecimal> byProduct=leaks.stream().collect(Collectors.groupingBy(r->r.product.name(),Collectors.reducing(BigDecimal.ZERO,r->r.leakAmount,BigDecimal::add)));
 Map<String,BigDecimal> byGl=leaks.stream().collect(Collectors.groupingBy(r->r.glCode,Collectors.reducing(BigDecimal.ZERO,r->r.leakAmount,BigDecimal::add)));
 return Map.of("totalLeakCount",leaks.size(),"totalLeakAmount",total,"byProduct",byProduct,"byGl",byGl,"unpricedCount",all.stream().filter(r->"NO_VALID_PRICE".equals(r.status)).count(),"processed",all.size());}
}
