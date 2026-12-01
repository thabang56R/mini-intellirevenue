
package za.co.miniintellirevenue.entity;

import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "investigation_audit")
public class InvestigationAudit {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    public Long id;

    @Column(nullable = false)
    public Long investigationId;

    public String action;

    public String performedBy;

    @Column(length = 2000)
    public String details;

    public LocalDateTime createdAt = LocalDateTime.now();
}
