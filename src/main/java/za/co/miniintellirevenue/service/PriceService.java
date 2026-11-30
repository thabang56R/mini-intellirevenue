package za.co.miniintellirevenue.service;
import za.co.miniintellirevenue.entity.*;import za.co.miniintellirevenue.repository.*;import org.springframework.stereotype.Service;import org.springframework.transaction.annotation.Transactional;import java.time.LocalDate;import java.util.*;
@Service public class PriceService {
 private final PriceConfigRepository repo;private final PriceValidationService validation;
 public PriceService(PriceConfigRepository r,PriceValidationService v){repo=r;validation=v;}
 @Transactional public PriceConfig create(PriceConfig p){p.id=null;p.createdAt=null;p.isActive=true;validation.requireValid(p);p.versionNumber=repo.findByProductOrderByVersionNumberDesc(p.product).stream().mapToInt(x->x.versionNumber).max().orElse(0)+1;return repo.save(p);}
 public List<PriceConfig> active(){return repo.findByIsActiveTrue();}
 public PriceConfig onDate(Product product,LocalDate date){return repo.findByProductOrderByVersionNumberDesc(product).stream().filter(p->!date.isBefore(p.effectiveDate)&&!date.isAfter(p.expiryDate)).max(Comparator.comparingInt(p->p.versionNumber)).orElseThrow(()->new IllegalArgumentException("No applicable price for "+product+" on "+date));}
 @Transactional public PriceConfig revise(Long id,PriceConfig next){PriceConfig old=repo.findById(id).orElseThrow(()->new IllegalArgumentException("Unknown price"));if(!old.isActive)throw new IllegalArgumentException("Price already inactive");if(next.product!=old.product)throw new IllegalArgumentException("Cannot change product when revising");if(!next.effectiveDate.isAfter(old.effectiveDate))throw new IllegalArgumentException("New version must start after previous version"); // Validate BEFORE modifying old record.
 // The new effective date must differ from the active predecessor's start date.
 validation.requireValid(next);old.isActive=false;repo.save(old);return create(next);}
}
