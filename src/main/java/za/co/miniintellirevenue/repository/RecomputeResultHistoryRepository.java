package za.co.miniintellirevenue.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import za.co.miniintellirevenue.entity.RecomputeResultHistory;

import java.util.List;

public interface RecomputeResultHistoryRepository
        extends JpaRepository<RecomputeResultHistory, Long> {

    List<RecomputeResultHistory>
    findByChargeRecordIdOrderByArchivedAtDesc(Long chargeRecordId);
}