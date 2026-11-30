package za.co.miniintellirevenue.entity;
import jakarta.persistence.*;import java.math.BigDecimal;import java.time.LocalDate;
@Entity public class ChargeRecord {
 @Id @GeneratedValue(strategy=GenerationType.IDENTITY) public Long id;
 public String customerId;
 @Enumerated(EnumType.STRING) public Product product;
 @Column(precision=19,scale=2) public BigDecimal amount,expectedCharge,actualCharged;
 public LocalDate transactionDate;
 public String glCode,status;
}
