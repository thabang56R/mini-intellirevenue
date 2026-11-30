package za.co.miniintellirevenue.repository;
import za.co.miniintellirevenue.entity.*;import org.springframework.data.jpa.repository.JpaRepository;import java.util.List;
public interface CustomerPricingDataRepository extends JpaRepository<CustomerPricingData,Long>{List<CustomerPricingData> findByProduct(Product product);}
