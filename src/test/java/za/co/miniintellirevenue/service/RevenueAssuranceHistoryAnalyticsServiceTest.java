package za.co.miniintellirevenue.service;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import za.co.miniintellirevenue.entity.Product;
import za.co.miniintellirevenue.entity.RecomputeResultHistory;
import za.co.miniintellirevenue.repository.RecomputeResultHistoryRepository;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class RevenueAssuranceHistoryAnalyticsServiceTest {

    private RecomputeResultHistoryRepository repository;
    private RevenueAssuranceHistoryAnalyticsService service;

    @BeforeEach
    void setUp() {
        repository = mock(RecomputeResultHistoryRepository.class);
        service = new RevenueAssuranceHistoryAnalyticsService(repository);
    }

    private RecomputeResultHistory record(
            Product product,
            String status,
            String amount,
            LocalDateTime checkedAt) {

        RecomputeResultHistory result = new RecomputeResultHistory();
        result.product = product;
        result.status = status;
        result.leakAmount = amount == null
                ? null
                : new BigDecimal(amount);
        result.checkedAt = checkedAt;

        return result;
    }

    private void assertAmount(String expected, BigDecimal actual) {
        assertEquals(
                0,
                new BigDecimal(expected).compareTo(actual)
        );
    }

    @Test
    void calculatesHistoricalUnderchargesAndOvercharges() {
        LocalDateTime date = LocalDateTime.of(2026, 12, 17, 10, 0);

        when(repository.findAll()).thenReturn(List.of(
                record(Product.PERSONAL_LOAN, "LEAK", "15.00", date),
                record(Product.PERSONAL_LOAN, "LEAK", "-5.00", date),
                record(Product.PERSONAL_LOAN, "PASS", "0.00", date)
        ));

        var report = service.observations();

        assertEquals(1, report.size());

        var row = report.get(0);

        assertEquals(LocalDate.of(2026, 12, 17),
                row.recomputationDate());
        assertEquals("PERSONAL_LOAN", row.product());
        assertEquals(3, row.archivedObservations());
        assertEquals(1, row.passedObservations());
        assertEquals(1, row.underchargeObservations());
        assertEquals(1, row.overchargeObservations());
        assertEquals(0, row.exceptionObservations());

        assertAmount("15.00", row.observedUnderchargeAmount());
        assertAmount("5.00", row.observedOverchargeAmount());
        assertAmount("10.00", row.observedNetLeakage());
    }

    @Test
    void keepsProductsSeparateAndSorted() {
        LocalDateTime date = LocalDateTime.of(2026, 12, 17, 10, 0);

        when(repository.findAll()).thenReturn(List.of(
                record(Product.SAVINGS, "LEAK", "8.00", date),
                record(Product.CREDIT_CARD, "LEAK", "3.00", date)
        ));

        var report = service.observations();

        assertEquals(2, report.size());
        assertEquals("CREDIT_CARD", report.get(0).product());
        assertEquals("SAVINGS", report.get(1).product());

        assertAmount("3.00", report.get(0).observedNetLeakage());
        assertAmount("8.00", report.get(1).observedNetLeakage());
    }

    @Test
    void separatesDifferentRecomputationDates() {
        when(repository.findAll()).thenReturn(List.of(
                record(
                        Product.SAVINGS,
                        "LEAK",
                        "10.00",
                        LocalDateTime.of(2026, 12, 17, 10, 0)
                ),
                record(
                        Product.SAVINGS,
                        "LEAK",
                        "5.00",
                        LocalDateTime.of(2026, 12, 18, 10, 0)
                )
        ));

        var report = service.observations();

        assertEquals(2, report.size());

        assertEquals(LocalDate.of(2026, 12, 17),
                report.get(0).recomputationDate());
        assertEquals(LocalDate.of(2026, 12, 18),
                report.get(1).recomputationDate());

        assertAmount("10.00", report.get(0).observedNetLeakage());
        assertAmount("5.00", report.get(1).observedNetLeakage());
    }

    @Test
    void countsRepeatedSnapshotsAsObservations() {
        LocalDateTime date = LocalDateTime.of(2026, 12, 17, 10, 0);

        var first = record(
                Product.PERSONAL_LOAN, "LEAK", "10.00", date);
        first.chargeRecordId = 101L;

        var second = record(
                Product.PERSONAL_LOAN, "LEAK", "10.00", date);
        second.chargeRecordId = 101L;

        when(repository.findAll()).thenReturn(
                List.of(first, second)
        );

        var report = service.observations();

        assertEquals(1, report.size());
        assertEquals(2, report.get(0).archivedObservations());
        assertEquals(2, report.get(0).underchargeObservations());

        // Two historical observations, not a current balance.
        assertAmount("20.00", report.get(0).observedNetLeakage());
    }

    @Test
    void handlesMissingDatesAndUnknownProducts() {
        LocalDateTime date = LocalDateTime.of(2026, 12, 17, 10, 0);

        when(repository.findAll()).thenReturn(List.of(
                record(null, "LEAK", "4.00", date),
                record(Product.SAVINGS, "LEAK", "9.00", null)
        ));

        var report = service.observations();

        assertEquals(1, report.size());
        assertEquals("UNKNOWN", report.get(0).product());
        assertAmount("4.00", report.get(0).observedNetLeakage());
    }

    @Test
    void countsExceptionsWithoutAddingLeakage() {
        LocalDateTime date = LocalDateTime.of(2026, 12, 17, 10, 0);

        when(repository.findAll()).thenReturn(List.of(
                record(Product.SAVINGS, "MISSING_ACTUAL", null, date),
                record(Product.SAVINGS, "NO_VALID_PRICE", "0.00", date),
                record(Product.SAVINGS, "LEAK", null, date)
        ));

        var report = service.observations();

        assertEquals(1, report.size());
        assertEquals(3, report.get(0).archivedObservations());
        assertEquals(3, report.get(0).exceptionObservations());

        assertAmount("0.00", report.get(0).observedNetLeakage());
    }

    @Test
    void returnsEmptyReportWhenHistoryIsEmpty() {
        when(repository.findAll()).thenReturn(List.of());

        assertTrue(service.observations().isEmpty());
    }

    @Test
    void doesNotModifyHistoryRepository() {
        when(repository.findAll()).thenReturn(List.of());

        service.observations();

        verify(repository).findAll();
        verifyNoMoreInteractions(repository);
    }
}