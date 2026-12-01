
package za.co.miniintellirevenue.entity;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.LocalDateTime;

@Entity
@Table(name = "investigation_cases")
public class InvestigationCase {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    public Long id;

    @Column(nullable = false, unique = true)
    public Long chargeRecordId;

    public String classification;

    @Column(precision = 19, scale = 2)
    public BigDecimal expectedCharge;

    @Column(precision = 19, scale = 2)
    public BigDecimal actualCharge;

    @Column(precision = 19, scale = 2)
    public BigDecimal difference;

    @Column(nullable = false)
    public String status = "OPEN";

    public String assignedTo;

    @Column(length = 2000)
    public String rootCause;

    @Column(length = 2000)
    public String resolution;

    public LocalDateTime createdAt = LocalDateTime.now();

    public LocalDateTime updatedAt = LocalDateTime.now();
}
