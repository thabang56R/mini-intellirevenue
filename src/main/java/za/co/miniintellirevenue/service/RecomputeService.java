
package za.co.miniintellirevenue.service;

import za.co.miniintellirevenue.entity.*;
import za.co.miniintellirevenue.repository.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.*;
import java.util.stream.Collectors;

@Service
public class RecomputeService {

    private final ChargeRecordRepository charges;
    private final RecomputeResultRepository results;
    private final RecomputeResultHistoryRepository history;
    private final PricingEngineService engine;

    public RecomputeService(
            ChargeRecordRepository c,
            RecomputeResultRepository r,
            RecomputeResultHistoryRepository h,
            PricingEngineService e) {
        charges = c;
        results = r;
        history = h;
        engine = e;
    }

    @Transactional
    public Map<String, Object> run() {

        List<RecomputeResult> previousResults = results.findAll();

        if (!previousResults.isEmpty()) {
            List<RecomputeResultHistory> archived =
                    previousResults.stream()
                            .map(RecomputeResultHistory::from)
                            .toList();

            history.saveAll(archived);
        }

        results.deleteAllInBatch();

        int leaks = 0;
        int overcharges = 0;
        int missing = 0;
        int passes = 0;

        for (ChargeRecord c : charges.findAll()) {

            RecomputeResult r = new RecomputeResult();

            r.chargeRecordId = c.id;
            r.product = c.product;
            r.glCode = c.glCode;
            r.actualCharged = c.actualCharged;

            try {
                r.expectedCharge = engine.expected(
                        c.product,
                        c.amount,
                        c.transactionDate
                );

                if (c.actualCharged == null) {
                    r.leakAmount = BigDecimal.ZERO;
                    r.status = "MISSING_ACTUAL";
                    r.reason = "Actual charge is missing";
                    missing++;

                } else {
                    r.leakAmount = r.expectedCharge
                            .subtract(c.actualCharged);

                    int comparison = r.leakAmount.signum();

                    if (comparison > 0) {
                        r.status = "LEAK";
                        r.reason = "UNDERCHARGE";
                        leaks++;

                    } else if (comparison < 0) {
                        r.status = "LEAK";
                        r.reason = "OVERCHARGE";
                        overcharges++;

                    } else {
                        r.status = "PASS";
                        r.reason = "";
                        passes++;
                    }
                }

            } catch (IllegalArgumentException ex) {
                r.expectedCharge = c.expectedCharge;
                r.leakAmount = BigDecimal.ZERO;
                r.status = "NO_VALID_PRICE";
                r.reason = ex.getMessage();
                missing++;
            }

            c.status = r.status;

            charges.save(c);
            results.save(r);
        }

        return Map.of(
                "leaks", leaks + overcharges,
                "undercharges", leaks,
                "overcharges", overcharges,
                "passes", passes,
                "exceptions", missing,
                "processed", leaks + overcharges + passes + missing
        );
    }

    public List<RecomputeResult> leaks() {
        return results.findByStatus("LEAK");
    }

    public Map<String, Object> summary() {

        List<RecomputeResult> all = results.findAll();

        List<RecomputeResult> discrepancies = all.stream()
                .filter(r -> "LEAK".equals(r.status))
                .toList();

        BigDecimal netDifference = discrepancies.stream()
                .map(r -> r.leakAmount)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        BigDecimal underchargeTotal = discrepancies.stream()
                .filter(r -> r.leakAmount.signum() > 0)
                .map(r -> r.leakAmount)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        BigDecimal overchargeTotal = discrepancies.stream()
                .filter(r -> r.leakAmount.signum() < 0)
                .map(r -> r.leakAmount.abs())
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        Map<String, BigDecimal> byProduct = discrepancies.stream()
                .collect(Collectors.groupingBy(
                        r -> r.product.name(),
                        Collectors.reducing(
                                BigDecimal.ZERO,
                                r -> r.leakAmount,
                                BigDecimal::add
                        )
                ));

        Map<String, BigDecimal> byGl = discrepancies.stream()
                .collect(Collectors.groupingBy(
                        r -> r.glCode,
                        Collectors.reducing(
                                BigDecimal.ZERO,
                                r -> r.leakAmount,
                                BigDecimal::add
                        )
                ));

        return Map.of(
                "totalLeakCount", discrepancies.size(),
                "totalLeakAmount", netDifference,
                "underchargeAmount", underchargeTotal,
                "overchargeAmount", overchargeTotal,
                "underchargeCount", discrepancies.stream()
                        .filter(r -> r.leakAmount.signum() > 0).count(),
                "overchargeCount", discrepancies.stream()
                        .filter(r -> r.leakAmount.signum() < 0).count(),
                "byProduct", byProduct,
                "byGl", byGl,
                "unpricedCount", all.stream()
                        .filter(r -> "NO_VALID_PRICE".equals(r.status)).count(),
                "processed", all.size()
        );
    }
}

