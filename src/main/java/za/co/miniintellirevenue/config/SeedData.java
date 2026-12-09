package za.co.miniintellirevenue.config;
import za.co.miniintellirevenue.entity.*;import za.co.miniintellirevenue.repository.*;import za.co.miniintellirevenue.service.*;import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;import org.springframework.context.annotation.*;import java.math.*;import java.time.*;import java.util.*;
@Configuration
@ConditionalOnProperty(name = "app.seed.enabled", havingValue = "true")
public class SeedData {
 private static BigDecimal bd(String s){return new BigDecimal(s);}
 @Bean CommandLineRunner seed(PriceConfigRepository prices,ChargeRecordRepository charges,CustomerPricingDataRepository customers,PriceValidationService validation,PricingEngineService engine){return args->{
 LocalDate today=LocalDate.now();Product[] products=Product.values();
 // Historical records are kept. One currently valid config per product.
 for(int i=0;i<20;i++){Product p=products[i%3];PriceConfig c=new PriceConfig();c.product=p;c.rate=bd("0.015");c.fee=bd("10.00");c.minFee=bd("5.00");c.maxFee=bd("250.00");c.regulatorCap=bd("200.00");c.effectiveDate=today.minusDays(700-i*30L);c.expiryDate=today.minusDays(671-i*30L);c.glCode="40000"+(i%3+1);c.isActive=false;c.versionNumber=i/3+1;c.createdBy="SEED";prices.save(c);}
 for(int i=0;i<3;i++){PriceConfig c=new PriceConfig();c.product=products[i];c.rate=bd("0.015");c.fee=bd("10");c.minFee=bd("5");c.maxFee=bd("250");c.regulatorCap=bd("200");c.effectiveDate=today.minusDays(20);c.expiryDate=today.plusDays(365);c.glCode="40000"+(i+1);c.createdBy="SEED";c.versionNumber=8;validation.requireValid(c);prices.save(c);}
 // Three deliberately invalid inputs are preserved in seed-invalid-prices.sql, never inserted into live configs.
 Random random=new Random(2027);for(int i=0;i<100;i++){ChargeRecord c=new ChargeRecord();c.customerId="C"+(10000+i);c.product=products[i%3];c.amount=BigDecimal.valueOf(500+random.nextInt(25000));c.transactionDate=i<2?today.minusDays(900):today.minusDays(random.nextInt(19));c.glCode="40000"+(i%3+1);c.expectedCharge=i<2?bd("0"):engine.expected(c.product,c.amount,c.transactionDate);c.actualCharged=i>=2&&i<7?c.expectedCharge.subtract(bd("3.00")):c.expectedCharge;c.status="NEW";charges.save(c);}
 // Synthetic churn labels use a probabilistic data-generating process, not fixed labels.
 for(int i=0;i<1000;i++){CustomerPricingData d=new CustomerPricingData();d.customerId="SYN"+i;d.product=products[i%3];int price=150+((i/3)%3)*25;d.priceCharged=BigDecimal.valueOf(price);d.income=BigDecimal.valueOf(6000+random.nextInt(65000));d.age=20+random.nextInt(48);d.creditScore=350+random.nextInt(450);d.transactionCount=1+random.nextInt(100);double z=-1.1+0.027*(price-175)-0.000025*(d.income.doubleValue()-30000)-0.003*(d.creditScore-600)+0.004*(d.age-40);double prob=1/(1+Math.exp(-z));d.didLeave=random.nextDouble()<prob;customers.save(d);}
 };}
}
