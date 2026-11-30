package za.co.miniintellirevenue.service;
import za.co.miniintellirevenue.entity.*;import za.co.miniintellirevenue.repository.*;import org.junit.jupiter.api.*;import java.math.BigDecimal;import java.time.LocalDate;import static org.junit.jupiter.api.Assertions.*;import static org.mockito.Mockito.*;
class PriceValidationServiceTest {
 PriceConfigRepository repo=mock(PriceConfigRepository.class);PriceValidationService service=new PriceValidationService(repo);
 PriceConfig valid(){PriceConfig p=new PriceConfig();p.product=Product.PERSONAL_LOAN;p.fee=new BigDecimal("10");p.minFee=new BigDecimal("5");p.maxFee=new BigDecimal("20");p.regulatorCap=new BigDecimal("15");p.rate=new BigDecimal("0.1");p.effectiveDate=LocalDate.now();p.expiryDate=LocalDate.now().plusDays(30);p.glCode="400001";return p;}
 boolean passes(PriceConfig p,String rule){return service.validate(p).stream().filter(r->r.ruleName().equals(rule)).findFirst().orElseThrow().result().equals("PASS");}
 @Test void feeRange(){assertTrue(passes(valid(),"FEE_RANGE"));PriceConfig p=valid();p.fee=new BigDecimal("30");assertFalse(passes(p,"FEE_RANGE"));}
 @Test void cap(){assertTrue(passes(valid(),"REGULATOR_CAP"));PriceConfig p=valid();p.regulatorCap=new BigDecimal("9");assertFalse(passes(p,"REGULATOR_CAP"));}
 @Test void dates(){assertTrue(passes(valid(),"DATES"));PriceConfig p=valid();p.effectiveDate=LocalDate.now().plusDays(31);assertFalse(passes(p,"DATES"));}
 @Test void gl(){assertTrue(passes(valid(),"GL_CODE"));PriceConfig p=valid();p.glCode="ABC";assertFalse(passes(p,"GL_CODE"));}
 @Test void rate(){assertTrue(passes(valid(),"NON_NEGATIVE"));PriceConfig p=valid();p.rate=new BigDecimal("1.1");assertFalse(passes(p,"NON_NEGATIVE"));}
 @Test void duplicates(){assertTrue(passes(valid(),"NO_DUPLICATE"));PriceConfig p=valid();when(repo.existsByProductAndEffectiveDateAndIsActiveTrue(p.product,p.effectiveDate)).thenReturn(true);assertFalse(passes(p,"NO_DUPLICATE"));}
}
