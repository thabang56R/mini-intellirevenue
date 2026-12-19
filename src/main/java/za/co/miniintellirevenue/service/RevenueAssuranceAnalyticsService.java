package za.co.miniintellirevenue.service;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import za.co.miniintellirevenue.entity.RecomputeResult;
import za.co.miniintellirevenue.repository.RecomputeResultRepository;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

@Service
public class RevenueAssuranceAnalyticsService {

    private final RecomputeResultRepository results;

    public RevenueAssuranceAnalyticsService(
            RecomputeResultRepository results) {
        this.results = results;
    }

    public record ProductExposure(
            String product,
            long passedTransactions,
            long undercharges,
            long overcharges,
            BigDecimal totalUndercharged,
            BigDecimal totalOvercharged,
            BigDecimal netLeakage
    ) {}

    public record DailyLeakage(
            LocalDate date,
            long undercharges,
            long overcharges,
            BigDecimal totalUndercharged,
            BigDecimal totalOvercharged,
            BigDecimal netLeakage
    ) {}

    private static class Totals {
        long passed;
        long undercharges;
        long overcharges;

        BigDecimal undercharged = BigDecimal.ZERO;
        BigDecimal overcharged = BigDecimal.ZERO;

        void include(RecomputeResult result) {

            if ("PASS".equals(result.status)) {
                passed++;
                return;
            }

            if (!"LEAK".equals(result.status)
                    || result.leakAmount == null) {
                return;
            }

            if (result.leakAmount.signum() > 0) {
                undercharges++;
                undercharged = undercharged.add(
                        result.leakAmount
                );
            } else if (result.leakAmount.signum() < 0) {
                overcharges++;
                overcharged = overcharged.add(
                        result.leakAmount.abs()
                );
            }
        }

        BigDecimal net() {
            return undercharged.subtract(overcharged);
        }
    }

    @Transactional(readOnly = true)
    public List<ProductExposure> products() {

        Map<String, Totals> grouped = new TreeMap<>();

        for (RecomputeResult result : results.findAll()) {

            String product = result.product == null
                    ? "UNKNOWN"
                    : result.product.name();

            grouped.computeIfAbsent(
                    product,
                    key -> new Totals()
            ).include(result);
        }

        List<ProductExposure> report = new ArrayList<>();

        grouped.forEach((product, totals) ->
                report.add(new ProductExposure(
                        product,
                        totals.passed,
                        totals.undercharges,
                        totals.overcharges,
                        totals.undercharged,
                        totals.overcharged,
                        totals.net()
                ))
        );

        return report;
    }

    @Transactional(readOnly = true)
    public List<DailyLeakage> trends() {

        Map<LocalDate, Totals> grouped = new TreeMap<>();

        for (RecomputeResult result : results.findAll()) {

            if (result.checkedAt == null) {
                continue;
            }

            LocalDate date = result.checkedAt.toLocalDate();

            grouped.computeIfAbsent(
                    date,
                    key -> new Totals()
            ).include(result);
        }

        List<DailyLeakage> report = new ArrayList<>();

        grouped.forEach((date, totals) ->
                report.add(new DailyLeakage(
                        date,
                        totals.undercharges,
                        totals.overcharges,
                        totals.undercharged,
                        totals.overcharged,
                        totals.net()
                ))
        );

        return report;
    }
}