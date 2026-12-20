package za.co.miniintellirevenue.service;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;

@Service
public class RevenueAssuranceKpiService {

    private final RevenueAssuranceReportService reports;

    public RevenueAssuranceKpiService(
            RevenueAssuranceReportService reports) {
        this.reports = reports;
    }

    public record KpiSummary(
            long totalTransactions,
            long passedTransactions,
            long undercharges,
            long overcharges,
            long reconciliationExceptions,
            BigDecimal passRate,
            BigDecimal underchargeRate,
            BigDecimal overchargeRate,
            BigDecimal exceptionRate,
            BigDecimal totalUndercharged,
            BigDecimal totalOvercharged,
            BigDecimal netLeakage,
            long openInvestigations,
            long inProgressInvestigations,
            long resolvedInvestigations,
            BigDecimal investigationResolutionRate
    ) {}

    private BigDecimal percentage(long numerator, long denominator) {

        if (denominator <= 0) {
            return BigDecimal.ZERO.setScale(2);
        }

        return BigDecimal.valueOf(numerator)
                .multiply(BigDecimal.valueOf(100))
                .divide(
                        BigDecimal.valueOf(denominator),
                        2,
                        RoundingMode.HALF_UP
                );
    }

    @Transactional(readOnly = true)
    public KpiSummary summary() {

        RevenueAssuranceReportService.Summary source =
                reports.summary();

        long total = source.totalTransactions();
        long passed = source.passedTransactions();
        long undercharges = source.undercharges();
        long overcharges = source.overcharges();

        long exceptions = total
                - passed
                - undercharges
                - overcharges;

        if (exceptions < 0) {
            throw new IllegalStateException(
                    "Revenue Assurance result counts exceed total transactions"
            );
        }

        long open = source.openInvestigations();
        long inProgress = source.inProgressInvestigations();
        long resolved = source.resolvedInvestigations();

        long totalInvestigations = open + inProgress + resolved;

        return new KpiSummary(
                total,
                passed,
                undercharges,
                overcharges,
                exceptions,
                percentage(passed, total),
                percentage(undercharges, total),
                percentage(overcharges, total),
                percentage(exceptions, total),
                source.totalUndercharged(),
                source.totalOvercharged(),
                source.netDifference(),
                open,
                inProgress,
                resolved,
                percentage(resolved, totalInvestigations)
        );
    }
}