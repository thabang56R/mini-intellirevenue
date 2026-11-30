package za.co.miniintellirevenue.service;
import za.co.miniintellirevenue.entity.ChargeRecord;import za.co.miniintellirevenue.repository.ChargeRecordRepository;import org.springframework.stereotype.Service;import java.math.BigDecimal;import java.util.*;import java.util.stream.Collectors;
@Service public class GlCompletenessService {
 private final ChargeRecordRepository repo;public GlCompletenessService(ChargeRecordRepository r){repo=r;}
 public record GlCheck(String glCode,BigDecimal expectedTotal,BigDecimal actualTotal,BigDecimal gap,String status){}
 public List<GlCheck> check(){return repo.findAll().stream().filter(c->c.glCode!=null).collect(Collectors.groupingBy(c->c.glCode)).entrySet().stream().map(e->{BigDecimal expected=e.getValue().stream().map(c->c.expectedCharge==null?BigDecimal.ZERO:c.expectedCharge).reduce(BigDecimal.ZERO,BigDecimal::add);BigDecimal actual=e.getValue().stream().map(c->c.actualCharged==null?BigDecimal.ZERO:c.actualCharged).reduce(BigDecimal.ZERO,BigDecimal::add);BigDecimal gap=expected.subtract(actual);return new GlCheck(e.getKey(),expected,actual,gap,gap.signum()==0?"PASS":"GAP");}).sorted(Comparator.comparing(GlCheck::glCode)).toList();}
}
