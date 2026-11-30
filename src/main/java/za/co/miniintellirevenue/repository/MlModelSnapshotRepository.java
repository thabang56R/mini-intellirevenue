package za.co.miniintellirevenue.repository;
import za.co.miniintellirevenue.entity.*;import org.springframework.data.jpa.repository.JpaRepository;import java.util.Optional;
public interface MlModelSnapshotRepository extends JpaRepository<MlModelSnapshot,Long>{Optional<MlModelSnapshot> findFirstByProductOrderByTrainedAtDesc(Product p);}
