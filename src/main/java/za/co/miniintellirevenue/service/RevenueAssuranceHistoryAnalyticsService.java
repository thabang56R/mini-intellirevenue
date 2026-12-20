package za.co.miniintellirevenue.service;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import za.co.miniintellirevenue.entity.RecomputeResultHistory;
import za.co.miniintellirevenue.repository.RecomputeResultHistoryRepository;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

@Service
public class RevenueAssuranceHistoryAnalyticsService {

    private final RecomputeResultHistoryRepository history;

    public RevenueAssuranceHistoryAnalyticsService(
            RecomputeResultHistoryRepository history) {
        this.history = history;
    }

    public record HistoricalObservation(
            LocalDate recomputationDate,
            String product,
            long archivedObservations,
            long passedObservations,
            long underchargeObservations,
            long overchargeObservations,
            long exceptionObservations,
            BigDecimal observedUnderchargeAmount,
            BigDecimal observedOverchargeAmount,
            BigDecimal observedNetLeakage
    ) {}

    private static class Totals {
        long observations;
        long passes;
        long undercharges;
        long overcharges;
        long exceptions;

        BigDecimal undercharged = BigDecimal.ZERO;
        BigDecimal overcharged = BigDecimal.ZERO;

        void include(RecomputeResultHistory result) {
            observations++;

            if ("PASS".equals(result.status)) {
                passes++;
                return;
            }

            if ("LEAK".equals(result.status)
                    && result.leakAmount != null) {

                if (result.leakAmount.signum() > 0) {
                    undercharges++;
                    undercharged = undercharged.add(result.leakAmount);
                    return;
                }

                if (result.leakAmount.signum() < 0) {
                    overcharges++;
                    overcharged = overcharged.add(
                            result.leakAmount.abs());
                    return;
                }
            }

            exceptions++;
        }

        BigDecimal net() {
            return undercharged.subtract(overcharged);
        }
    }

    @Transactional(readOnly = true)
    public List<HistoricalObservation> observations() {

        Map<LocalDate, Map<String, Totals>> grouped =
                new TreeMap<>();

        for (RecomputeResultHistory result : history.findAll()) {

            if (result.checkedAt == null) {
                continue;
            }

            LocalDate date = result.checkedAt.toLocalDate();

            String product = result.product == null
                    ? "UNKNOWN"
                    : result.product.name();

            grouped
                    .computeIfAbsent(date, ignored -> new TreeMap<>())
                    .computeIfAbsent(product, ignored -> new Totals())
                    .include(result);
        }

        List<HistoricalObservation> report = new ArrayList<>();

        grouped.forEach((date, products) ->
                products.forEach((product, totals) ->
                        report.add(new HistoricalObservation(
                                date,
                                product,
                                totals.observations,
                                totals.passes,
                                totals.undercharges,
                                totals.overcharges,
                                totals.exceptions,
                                totals.undercharged,
                                totals.overcharged,
                                totals.net()
                        ))
                )
        );

        return report;
    }
}