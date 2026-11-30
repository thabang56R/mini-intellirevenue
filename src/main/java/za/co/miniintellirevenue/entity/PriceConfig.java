package za.co.miniintellirevenue.entity;
import jakarta.persistence.*;import java.math.BigDecimal;import java.time.*;
@Entity @Table(indexes=@Index(columnList="product,effectiveDate")) public class PriceConfig {
 @Id @GeneratedValue(strategy=GenerationType.IDENTITY) public Long id;
 @Enumerated(EnumType.STRING) public Product product;
 @Column(precision=19,scale=8) public BigDecimal rate;
 @Column(precision=19,scale=2) public BigDecimal fee,minFee,maxFee,regulatorCap;
 public LocalDate effectiveDate,expiryDate;
 public String glCode;
 public boolean isActive=true;
 public String createdBy;
 public LocalDateTime createdAt;
 public int versionNumber=1;
 @PrePersist void created(){if(createdAt==null)createdAt=LocalDateTime.now();}
}
