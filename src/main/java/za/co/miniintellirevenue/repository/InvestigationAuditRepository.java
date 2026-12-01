
package za.co.miniintellirevenue.repository;

import za.co.miniintellirevenue.entity.InvestigationAudit;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface InvestigationAuditRepository
        extends JpaRepository<InvestigationAudit, Long> {

    List<InvestigationAudit> findByInvestigationIdOrderByCreatedAtAsc(
            Long investigationId
    );
}
