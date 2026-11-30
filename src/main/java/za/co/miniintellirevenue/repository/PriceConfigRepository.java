package za.co.miniintellirevenue.repository;
import za.co.miniintellirevenue.entity.*;import org.springframework.data.jpa.repository.JpaRepository;import java.util.*;
public interface PriceConfigRepository extends JpaRepository<PriceConfig,Long>{List<PriceConfig> findByProductOrderByVersionNumberDesc(Product product);List<PriceConfig> findByIsActiveTrue();boolean existsByProductAndEffectiveDateAndIsActiveTrue(Product p,java.time.LocalDate d);}
