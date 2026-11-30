package za.co.miniintellirevenue.service;
import za.co.miniintellirevenue.entity.*;import za.co.miniintellirevenue.repository.*;import za.co.miniintellirevenue.dto.Requests;import org.springframework.stereotype.Service;import java.math.*;import java.time.LocalDate;
@Service public class PricingEngineService {
 private final PriceService prices;private final ChargeRecordRepository charges;
 public PricingEngineService(PriceService p,ChargeRecordRepository c){prices=p;charges=c;}
 public BigDecimal expected(Product product,BigDecimal amount,LocalDate date){if(amount==null||amount.signum()<0)throw new IllegalArgumentException("Amount must be nonnegative");PriceConfig p=prices.onDate(product,date);BigDecimal raw=amount.multiply(p.rate).add(p.fee);return raw.max(p.minFee).min(p.maxFee).min(p.regulatorCap).setScale(2,RoundingMode.HALF_UP);}
 public ChargeRecord calculate(Requests.Calculate request){if(request.customerId()==null||request.product()==null||request.transactionDate()==null)throw new IllegalArgumentException("Missing required fields");PriceConfig p=prices.onDate(request.product(),request.transactionDate());ChargeRecord c=new ChargeRecord();c.customerId=request.customerId();c.product=request.product();c.amount=request.amount();c.transactionDate=request.transactionDate();c.expectedCharge=expected(c.product,c.amount,c.transactionDate);c.actualCharged=request.actualCharged();c.glCode=p.glCode;c.status="NEW";return charges.save(c);}
}
