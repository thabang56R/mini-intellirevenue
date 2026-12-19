package za.co.miniintellirevenue.service;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import za.co.miniintellirevenue.entity.Product;
import za.co.miniintellirevenue.entity.RecomputeResult;
import za.co.miniintellirevenue.repository.RecomputeResultRepository;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class RevenueAssuranceAnalyticsServiceTest {

    private RecomputeResultRepository repository;
    private RevenueAssuranceAnalyticsService service;

    @BeforeEach
    void setUp() {
        repository = mock(RecomputeResultRepository.class);
        service = new RevenueAssuranceAnalyticsService(repository);
    }

    private RecomputeResult result(
            Product product,
            String status,
            String amount,
            LocalDateTime checkedAt) {

        RecomputeResult item = new RecomputeResult();
        item.product = product;
        item.status = status;
        item.leakAmount = amount == null
                ? null
                : new BigDecimal(amount);
        item.checkedAt = checkedAt;
        return item;
    }

    @Test
    void calculatesUnderchargesAndOverchargesByProduct() {
        Product product = Product.PERSONAL_LOAN;

        when(repository.findAll()).thenReturn(List.of(
                result(product, "LEAK", "15.00", null),
                result(product, "LEAK", "-5.00", null),
                result(product, "PASS", "0.00", null)
        ));

        var report = service.products();

        assertEquals(1, report.size());

        var row = report.get(0);

        assertEquals("PERSONAL_LOAN", row.product());
        assertEquals(1, row.passedTransactions());
        assertEquals(1, row.undercharges());
        assertEquals(1, row.overcharges());
        assertEquals(0, new BigDecimal("15.00")
                .compareTo(row.totalUndercharged()));
        assertEquals(0, new BigDecimal("5.00")
                .compareTo(row.totalOvercharged()));
        assertEquals(0, new BigDecimal("10.00")
                .compareTo(row.netLeakage()));
    }

    @Test
    void keepsDifferentProductsSeparate() {
        when(repository.findAll()).thenReturn(List.of(
                result(Product.SAVINGS, "LEAK", "8.00", null),
                result(Product.CREDIT_CARD, "LEAK", "3.00", null)
        ));

        var report = service.products();

        assertEquals(2, report.size());
        assertEquals("CREDIT_CARD", report.get(0).product());
        assertEquals("SAVINGS", report.get(1).product());
    }

    @Test
    void supportsNegativeNetLeakage() {
        when(repository.findAll()).thenReturn(List.of(
                result(Product.SAVINGS, "LEAK", "2.00", null),
                result(Product.SAVINGS, "LEAK", "-9.00", null)
        ));

        var row = service.products().get(0);

        assertEquals(0, new BigDecimal("-7.00")
                .compareTo(row.netLeakage()));
    }

    @Test
    void handlesUnknownProductAndIgnoresExceptions() {
        when(repository.findAll()).thenReturn(List.of(
                result(null, "LEAK", "4.00", null),
                result(null, "MISSING_ACTUAL", null, null),
                result(null, "LEAK", "0.00", null)
        ));

        var row = service.products().get(0);

        assertEquals("UNKNOWN", row.product());
        assertEquals(1, row.undercharges());
        assertEquals(0, row.overcharges());
        assertEquals(0, new BigDecimal("4.00")
                .compareTo(row.netLeakage()));
    }

    @Test
    void groupsTrendsByRecomputationDate() {
        var day1 = LocalDateTime.of(2026, 12, 17, 10, 0);
        var day2 = LocalDateTime.of(2026, 12, 18, 11, 0);

        when(repository.findAll()).thenReturn(List.of(
                result(Product.SAVINGS, "LEAK", "10.00", day1),
                result(Product.SAVINGS, "LEAK", "-3.00", day1),
                result(Product.SAVINGS, "LEAK", "5.00", day2)
        ));

        var report = service.trends();

        assertEquals(2, report.size());

        assertEquals(LocalDate.of(2026, 12, 17),
                report.get(0).date());
        assertEquals(0, new BigDecimal("7.00")
                .compareTo(report.get(0).netLeakage()));

        assertEquals(LocalDate.of(2026, 12, 18),
                report.get(1).date());
        assertEquals(0, new BigDecimal("5.00")
                .compareTo(report.get(1).netLeakage()));
    }

    @Test
    void excludesRecordsWithoutRecomputationDate() {
        when(repository.findAll()).thenReturn(List.of(
                result(Product.SAVINGS, "LEAK", "10.00", null)
        ));

        assertTrue(service.trends().isEmpty());
    }

    @Test
    void returnsEmptyReportsWhenNoResultsExist() {
        when(repository.findAll()).thenReturn(List.of());

        assertTrue(service.products().isEmpty());
        assertTrue(service.trends().isEmpty());
    }

    @Test
    void doesNotModifyRepositoryData() {
        when(repository.findAll()).thenReturn(List.of(
                result(Product.SAVINGS, "LEAK", "5.00",
                        LocalDateTime.of(2026, 12, 19, 10, 0))
        ));

        service.products();
        service.trends();

        verify(repository, times(2)).findAll();
        verify(repository, never()).save(any());
        verify(repository, never()).delete(any());
    }
}