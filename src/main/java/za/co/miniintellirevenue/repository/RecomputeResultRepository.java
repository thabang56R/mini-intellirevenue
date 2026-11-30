package za.co.miniintellirevenue.repository;
import za.co.miniintellirevenue.entity.RecomputeResult;import org.springframework.data.jpa.repository.JpaRepository;import java.util.List;
public interface RecomputeResultRepository extends JpaRepository<RecomputeResult,Long>{List<RecomputeResult> findByStatus(String status);}
