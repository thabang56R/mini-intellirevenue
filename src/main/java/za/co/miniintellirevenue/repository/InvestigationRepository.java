
package za.co.miniintellirevenue.repository;

import za.co.miniintellirevenue.entity.InvestigationCase;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface InvestigationRepository
        extends JpaRepository<InvestigationCase, Long> {

    Optional<InvestigationCase> findByChargeRecordId(
            Long chargeRecordId
    );
}
