package za.co.miniintellirevenue.entity;
import jakarta.persistence.*;import java.math.BigDecimal;
@Entity public class CustomerPricingData {
 @Id @GeneratedValue(strategy=GenerationType.IDENTITY) public Long id;
 public String customerId;
 @Enumerated(EnumType.STRING) public Product product;
 @Column(precision=19,scale=2) public BigDecimal priceCharged,income;
 public int age,creditScore,transactionCount;
 public boolean didLeave;
}
