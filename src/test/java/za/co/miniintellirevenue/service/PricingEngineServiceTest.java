package za.co.miniintellirevenue.service;
import za.co.miniintellirevenue.entity.*;import za.co.miniintellirevenue.repository.*;import org.junit.jupiter.api.Test;import java.math.BigDecimal;import java.time.LocalDate;import static org.junit.jupiter.api.Assertions.*;import static org.mockito.Mockito.*;
class PricingEngineServiceTest {
 PriceService prices=mock(PriceService.class);PricingEngineService engine=new PricingEngineService(prices,mock(ChargeRecordRepository.class));
 PriceConfig setup(){PriceConfig p=new PriceConfig();p.rate=new BigDecimal("0.10");p.fee=new BigDecimal("5");p.minFee=new BigDecimal("10");p.maxFee=new BigDecimal("100");p.regulatorCap=new BigDecimal("80");when(prices.onDate(eq(Product.PERSONAL_LOAN),any())).thenReturn(p);return p;}
 @Test void minimum(){setup();assertEquals(new BigDecimal("10.00"),engine.expected(Product.PERSONAL_LOAN,new BigDecimal("10"),LocalDate.now()));}
 @Test void maximum(){PriceConfig p=setup();p.regulatorCap=new BigDecimal("200");assertEquals(new BigDecimal("100.00"),engine.expected(Product.PERSONAL_LOAN,new BigDecimal("5000"),LocalDate.now()));}
 @Test void cap(){setup();assertEquals(new BigDecimal("80.00"),engine.expected(Product.PERSONAL_LOAN,new BigDecimal("5000"),LocalDate.now()));}
}
