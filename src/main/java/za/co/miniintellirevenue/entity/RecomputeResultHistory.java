package za.co.miniintellirevenue.entity;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.LocalDateTime;

@Entity
@Table(name = "recompute_result_history")
public class RecomputeResultHistory {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    public Long id;

    @Column(name = "original_result_id")
    public Long originalResultId;

    @Column(name = "charge_record_id")
    public Long chargeRecordId;

    @Column(name = "gl_code")
    public String glCode;

    @Enumerated(EnumType.STRING)
    public Product product;

    @Column(name = "expected_charge", precision = 19, scale = 2)
    public BigDecimal expectedCharge;

    @Column(name = "actual_charged", precision = 19, scale = 2)
    public BigDecimal actualCharged;

    @Column(name = "leak_amount", precision = 19, scale = 2)
    public BigDecimal leakAmount;

    public String status;

    public String reason;

    @Column(name = "checked_at")
    public LocalDateTime checkedAt;

    @Column(name = "archived_at", nullable = false)
    public LocalDateTime archivedAt = LocalDateTime.now();

    public static RecomputeResultHistory from(RecomputeResult result) {

        RecomputeResultHistory history = new RecomputeResultHistory();

        history.originalResultId = result.id;
        history.chargeRecordId = result.chargeRecordId;
        history.glCode = result.glCode;
        history.product = result.product;
        history.expectedCharge = result.expectedCharge;
        history.actualCharged = result.actualCharged;
        history.leakAmount = result.leakAmount;
        history.status = result.status;
        history.reason = result.reason;
        history.checkedAt = result.checkedAt;

        return history;
    }
}