package za.co.miniintellirevenue.entity;
import jakarta.persistence.*;import java.math.BigDecimal;import java.time.LocalDateTime;
@Entity public class RecomputeResult {
 @Id @GeneratedValue(strategy=GenerationType.IDENTITY) public Long id;
 public Long chargeRecordId;
 public String glCode;
 @Enumerated(EnumType.STRING) public Product product;
 @Column(precision=19,scale=2) public BigDecimal expectedCharge,actualCharged,leakAmount;
 public String status,reason;
 public LocalDateTime checkedAt=LocalDateTime.now();
}
