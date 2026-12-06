
package za.co.miniintellirevenue.service;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import za.co.miniintellirevenue.entity.InvestigationCase;
import za.co.miniintellirevenue.entity.Product;
import za.co.miniintellirevenue.entity.RecomputeResult;
import za.co.miniintellirevenue.repository.InvestigationRepository;
import za.co.miniintellirevenue.repository.RecomputeResultRepository;

import java.math.BigDecimal;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class RevenueAssuranceReportServiceTest {

    @Mock
    private RecomputeResultRepository results;

    @Mock
    private InvestigationRepository investigations;

    @InjectMocks
    private RevenueAssuranceReportService service;

    private RecomputeResult undercharge;
    private RecomputeResult overcharge;
    private RecomputeResult passed;

    @BeforeEach
    void setUp() {
        undercharge = result(
                Product.PERSONAL_LOAN, "LEAK", "5.00");

        overcharge = result(
                Product.CREDIT_CARD, "LEAK", "-3.00");

        passed = result(
                Product.SAVINGS, "PASS", "0.00");
    }

    private RecomputeResult result(
            Product product, String status, String difference) {

        RecomputeResult r = new RecomputeResult();
        r.product = product;
        r.status = status;
        r.leakAmount = new BigDecimal(difference);
        return r;
    }

    private void mockData(List<RecomputeResult> data) {
        when(results.findAll()).thenReturn(data);
        when(investigations.findAll()).thenReturn(List.of());
    }

    // TC-RA-RPT-001
    @Test
    void shouldCalculateUndercharges() {

        mockData(List.of(undercharge, passed));

        var summary = service.summary();

        assertEquals(2, summary.totalTransactions());
        assertEquals(1, summary.undercharges());
        assertEquals(
                0,
                new BigDecimal("5.00")
                        .compareTo(summary.totalUndercharged())
        );
    }

    // TC-RA-RPT-002
    @Test
    void shouldCalculateOvercharges() {

        mockData(List.of(overcharge, passed));

        var summary = service.summary();

        assertEquals(1, summary.overcharges());
        assertEquals(
                0,
                new BigDecimal("3.00")
                        .compareTo(summary.totalOvercharged())
        );
    }

    // TC-RA-RPT-003
    @Test
    void shouldCalculateNetDifference() {

        mockData(List.of(undercharge, overcharge));

        var summary = service.summary();

        assertEquals(
                0,
                new BigDecimal("2.00")
                        .compareTo(summary.netDifference())
        );
    }

    // TC-RA-RPT-004
    @Test
    void shouldCountInvestigationStatuses() {

        when(results.findAll()).thenReturn(List.of());

        InvestigationCase open = investigation("OPEN");
        InvestigationCase progress = investigation("IN_PROGRESS");
        InvestigationCase resolved = investigation("RESOLVED");

        when(investigations.findAll())
                .thenReturn(List.of(open, progress, resolved));

        var summary = service.summary();

        assertEquals(1, summary.openInvestigations());
        assertEquals(1, summary.inProgressInvestigations());
        assertEquals(1, summary.resolvedInvestigations());
    }

    private InvestigationCase investigation(String status) {
        InvestigationCase item = new InvestigationCase();
        item.status = status;
        return item;
    }

    // TC-RA-RPT-005
    @Test
    void shouldGroupLeakageByProduct() {

        RecomputeResult second = result(
                Product.PERSONAL_LOAN, "LEAK", "7.00");

        mockData(List.of(undercharge, second, overcharge));

        var summary = service.summary();

        assertEquals(
                0,
                new BigDecimal("12.00").compareTo(
                        summary.leakageByProduct()
                                .get("PERSONAL_LOAN"))
        );

        assertFalse(
                summary.leakageByProduct()
                        .containsKey("CREDIT_CARD")
        );
    }

    // TC-RA-RPT-006
    @Test
    void shouldHandleEmptyData() {

        mockData(List.of());

        var summary = service.summary();

        assertEquals(0, summary.totalTransactions());
        assertEquals(0, summary.undercharges());
        assertEquals(0, summary.overcharges());
        assertEquals(0, summary.netDifference().signum());
        assertTrue(summary.leakageByProduct().isEmpty());
    }
}
