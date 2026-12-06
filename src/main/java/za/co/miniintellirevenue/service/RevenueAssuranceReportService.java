
package za.co.miniintellirevenue.service;

import org.springframework.stereotype.Service;

import za.co.miniintellirevenue.entity.InvestigationCase;
import za.co.miniintellirevenue.entity.RecomputeResult;
import za.co.miniintellirevenue.repository.InvestigationRepository;
import za.co.miniintellirevenue.repository.RecomputeResultRepository;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

@Service
public class RevenueAssuranceReportService {

    private final RecomputeResultRepository results;
    private final InvestigationRepository investigations;

    public RevenueAssuranceReportService(
            RecomputeResultRepository results,
            InvestigationRepository investigations) {
        this.results = results;
        this.investigations = investigations;
    }

    public record Summary(
            long totalTransactions,
            long passedTransactions,
            long undercharges,
            long overcharges,
            BigDecimal totalUndercharged,
            BigDecimal totalOvercharged,
            BigDecimal netDifference,
            long openInvestigations,
            long inProgressInvestigations,
            long resolvedInvestigations,
            Map<String, BigDecimal> leakageByProduct
    ) {}

    public Summary summary() {

        List<RecomputeResult> all = results.findAll();
        List<InvestigationCase> cases = investigations.findAll();

        long passed = 0;
        long undercharges = 0;
        long overcharges = 0;

        BigDecimal totalUndercharged = BigDecimal.ZERO;
        BigDecimal totalOvercharged = BigDecimal.ZERO;

        Map<String, BigDecimal> byProduct = new TreeMap<>();

        for (RecomputeResult result : all) {

            if ("PASS".equals(result.status)) {
                passed++;
                continue;
            }

            if (!"LEAK".equals(result.status)
                    || result.leakAmount == null) {
                continue;
            }

            BigDecimal difference = result.leakAmount;

            if (difference.signum() > 0) {

                undercharges++;
                totalUndercharged =
                        totalUndercharged.add(difference);

                String product = result.product == null
                        ? "UNKNOWN"
                        : result.product.name();

                byProduct.merge(
                        product,
                        difference,
                        BigDecimal::add
                );

            } else if (difference.signum() < 0) {

                overcharges++;
                totalOvercharged =
                        totalOvercharged.add(
                                difference.abs()
                        );
            }
        }

        long open = cases.stream()
                .filter(c -> "OPEN".equals(c.status))
                .count();

        long inProgress = cases.stream()
                .filter(c -> "IN_PROGRESS".equals(c.status))
                .count();

        long resolved = cases.stream()
                .filter(c -> "RESOLVED".equals(c.status))
                .count();

        return new Summary(
                all.size(),
                passed,
                undercharges,
                overcharges,
                totalUndercharged,
                totalOvercharged,
                totalUndercharged.subtract(totalOvercharged),
                open,
                inProgress,
                resolved,
                byProduct
        );
    }
}
