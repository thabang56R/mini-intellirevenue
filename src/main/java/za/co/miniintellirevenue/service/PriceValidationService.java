package za.co.miniintellirevenue.service;
import za.co.miniintellirevenue.entity.*;import za.co.miniintellirevenue.repository.*;import org.springframework.stereotype.Service;import java.time.LocalDate;import java.math.BigDecimal;import java.util.*;
@Service public class PriceValidationService {
 private final PriceConfigRepository repo;public PriceValidationService(PriceConfigRepository r){repo=r;}
 public record RuleResult(String ruleName,String result,String reason){}
 private void check(List<RuleResult> out,String name,boolean ok,String message){out.add(new RuleResult(name,ok?"PASS":"FAIL",ok?"Valid":message));}
 public List<RuleResult> validate(PriceConfig p){List<RuleResult> r=new ArrayList<>();
 check(r,"FEE_RANGE",p.fee!=null&&p.minFee!=null&&p.maxFee!=null&&p.minFee.compareTo(p.maxFee)<=0&&p.fee.compareTo(p.minFee)>=0&&p.fee.compareTo(p.maxFee)<=0,"Fee must be within min/max and min <= max");
 check(r,"REGULATOR_CAP",p.fee!=null&&p.regulatorCap!=null&&p.regulatorCap.signum()>=0&&p.fee.compareTo(p.regulatorCap)<=0,"Fee exceeds configured demo cap");
 check(r,"DATES",p.effectiveDate!=null&&p.expiryDate!=null&&!p.effectiveDate.isAfter(p.expiryDate)&&!p.effectiveDate.isAfter(LocalDate.now().plusDays(30)),"Invalid dates or effective date more than 30 days ahead");
 check(r,"GL_CODE",p.glCode!=null&&p.glCode.matches("\\d{6}"),"GL code must contain six digits");
 check(r,"NON_NEGATIVE",p.rate!=null&&p.rate.compareTo(BigDecimal.ZERO)>=0&&p.rate.compareTo(BigDecimal.ONE)<=0&&p.fee!=null&&p.fee.signum()>=0,"Rate must be 0..1 and fee >= 0");
 check(r,"NO_DUPLICATE",p.product!=null&&p.effectiveDate!=null&&!repo.existsByProductAndEffectiveDateAndIsActiveTrue(p.product,p.effectiveDate),"Active product/effective-date pair already exists");
 return r;}
 public void requireValid(PriceConfig p){List<RuleResult> failures=validate(p).stream().filter(x->x.result().equals("FAIL")).toList();if(!failures.isEmpty())throw new IllegalArgumentException("Validation failed: "+failures);}
}
