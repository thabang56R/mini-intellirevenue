package za.co.miniintellirevenue.service;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class RevenueAssuranceKpiServiceTest {

    @Mock
    private RevenueAssuranceReportService reports;

    @InjectMocks
    private RevenueAssuranceKpiService service;

    private RevenueAssuranceReportService.Summary summary(
            long total,
            long passed,
            long undercharges,
            long overcharges,
            long open,
            long inProgress,
            long resolved) {

        return new RevenueAssuranceReportService.Summary(
                total,
                passed,
                undercharges,
                overcharges,
                new BigDecimal("30.00"),
                new BigDecimal("5.00"),
                new BigDecimal("25.00"),
                open,
                inProgress,
                resolved,
                Map.of("SAVINGS", new BigDecimal("30.00"))
        );
    }

    private void assertAmount(String expected, BigDecimal actual) {
        assertEquals(
                0,
                new BigDecimal(expected).compareTo(actual)
        );
    }

    // TC-RA-KPI-001
    @Test
    void shouldCalculateTransactionRates() {

        when(reports.summary()).thenReturn(
                summary(100, 93, 5, 0, 0, 0, 1)
        );

        var result = service.summary();

        assertEquals(100, result.totalTransactions());
        assertEquals(93, result.passedTransactions());
        assertEquals(5, result.undercharges());
        assertEquals(0, result.overcharges());
        assertEquals(2, result.reconciliationExceptions());

        assertAmount("93.00", result.passRate());
        assertAmount("5.00", result.underchargeRate());
        assertAmount("0.00", result.overchargeRate());
        assertAmount("2.00", result.exceptionRate());
    }

    // TC-RA-KPI-002
    @Test
    void shouldHandleZeroTransactions() {

        when(reports.summary()).thenReturn(
                summary(0, 0, 0, 0, 0, 0, 0)
        );

        var result = service.summary();

        assertEquals(0, result.reconciliationExceptions());
        assertAmount("0.00", result.passRate());
        assertAmount("0.00", result.underchargeRate());
        assertAmount("0.00", result.overchargeRate());
        assertAmount("0.00", result.exceptionRate());
    }

    // TC-RA-KPI-003
    @Test
    void shouldRoundPercentagesToTwoDecimalPlaces() {

        when(reports.summary()).thenReturn(
                summary(3, 1, 1, 1, 0, 0, 0)
        );

        var result = service.summary();

        assertEquals(
                new BigDecimal("33.33"),
                result.passRate()
        );

        assertEquals(
                new BigDecimal("33.33"),
                result.underchargeRate()
        );

        assertEquals(
                new BigDecimal("33.33"),
                result.overchargeRate()
        );
    }

    // TC-RA-KPI-004
    @Test
    void shouldCalculateInvestigationResolutionRate() {

        when(reports.summary()).thenReturn(
                summary(10, 10, 0, 0, 2, 1, 3)
        );

        var result = service.summary();

        assertEquals(2, result.openInvestigations());
        assertEquals(1, result.inProgressInvestigations());
        assertEquals(3, result.resolvedInvestigations());

        assertAmount(
                "50.00",
                result.investigationResolutionRate()
        );
    }

    // TC-RA-KPI-005
    @Test
    void shouldHandleZeroInvestigations() {

        when(reports.summary()).thenReturn(
                summary(10, 10, 0, 0, 0, 0, 0)
        );

        var result = service.summary();

        assertAmount(
                "0.00",
                result.investigationResolutionRate()
        );
    }

    // TC-RA-KPI-006
    @Test
    void shouldPreserveFinancialTotals() {

        when(reports.summary()).thenReturn(
                summary(10, 8, 1, 1, 0, 0, 0)
        );

        var result = service.summary();

        assertAmount(
                "30.00",
                result.totalUndercharged()
        );

        assertAmount(
                "5.00",
                result.totalOvercharged()
        );

        assertAmount(
                "25.00",
                result.netLeakage()
        );
    }

    // TC-RA-KPI-007
    @Test
    void shouldRejectInconsistentCounts() {

        when(reports.summary()).thenReturn(
                summary(2, 2, 1, 0, 0, 0, 0)
        );

        assertThrows(
                IllegalStateException.class,
                () -> service.summary()
        );
    }
}