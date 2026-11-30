package za.co.miniintellirevenue.entity;
import jakarta.persistence.*;import java.time.LocalDateTime;
@Entity public class MlModelSnapshot {
 @Id @GeneratedValue(strategy=GenerationType.IDENTITY) public Long id;
 @Enumerated(EnumType.STRING) public Product product;
 public double w0,w1,w2,w3,w4;
 public double priceMean,priceStd,incomeMean,incomeStd,scoreMean,scoreStd,ageMean,ageStd;
 public double accuracy,precision,recall;
 public int tp,tn,fp,fn,trainingCount,testCount;
 public LocalDateTime trainedAt=LocalDateTime.now();
}
