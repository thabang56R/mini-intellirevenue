package za.co.miniintellirevenue.entity;
import jakarta.persistence.*;import java.math.BigDecimal;import java.time.*;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.NotBlank;

@Entity @Table(indexes=@Index(columnList="product,effectiveDate")) public class PriceConfig {
 @Id @GeneratedValue(strategy=GenerationType.IDENTITY) public Long id;

 @NotNull(message="Product is required")
 @Enumerated(EnumType.STRING) public Product product;

 @NotNull(message="Rate is required")
 @Column(precision=19,scale=8) public BigDecimal rate;

 @NotNull(message="Fee is required")
 @Column(precision=19,scale=2) public BigDecimal fee;

 @NotNull(message="Minimum fee is required")
 @Column(precision=19,scale=2) public BigDecimal minFee;

 @NotNull(message="Maximum fee is required")
 @Column(precision=19,scale=2) public BigDecimal maxFee;

 @NotNull(message="Regulatory cap is required")
 @Column(precision=19,scale=2) public BigDecimal regulatorCap;

 @NotNull(message="Effective date is required")
 public LocalDate effectiveDate;

 @NotNull(message="Expiry date is required")
 public LocalDate expiryDate;

 @NotBlank(message="GL code is required")
 public String glCode;
 public boolean isActive=true;
 public String createdBy;
 public LocalDateTime createdAt;
 public int versionNumber=1;
 @PrePersist void created(){if(createdAt==null)createdAt=LocalDateTime.now();}
}
