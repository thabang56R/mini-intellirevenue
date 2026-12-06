
package za.co.miniintellirevenue.service;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import za.co.miniintellirevenue.entity.Product;
import za.co.miniintellirevenue.entity.RecomputeResult;
import za.co.miniintellirevenue.repository.RecomputeResultRepository;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class RevenueAssuranceExceptionServiceTest {

    @Mock
    private RecomputeResultRepository results;

    @InjectMocks
    private RevenueAssuranceExceptionService service;

    private RecomputeResult missingActual;
    private RecomputeResult noValidPrice;
    private RecomputeResult passed;
    private RecomputeResult leak;

    @BeforeEach
    void setUp() {

        missingActual = result(
                1L,
                Product.PERSONAL_LOAN,
                "MISSING_ACTUAL"
        );

        noValidPrice = result(
                2L,
                Product.SAVINGS,
                "NO_VALID_PRICE"
        );

        passed = result(
                3L,
                Product.CREDIT_CARD,
                "PASS"
        );

        leak = result(
                4L,
                Product.CREDIT_CARD,
                "LEAK"
        );
    }

    private RecomputeResult result(
            Long id,
            Product product,
            String status) {

        RecomputeResult r = new RecomputeResult();
        r.id = id;
        r.chargeRecordId = id + 100;
        r.product = product;
        r.status = status;
        r.reason = status;
        return r;
    }

    private void mockData() {
        when(results.findAll()).thenReturn(
                List.of(missingActual, noValidPrice, passed, leak)
        );
    }

    // TC-RA-EXC-001
    @Test
    void shouldReturnOnlyExceptions() {

        mockData();

        var report = service.findExceptions(null, null);

        assertEquals(2, report.totalExceptions());
        assertEquals(2, report.exceptions().size());
    }

    // TC-RA-EXC-002
    @Test
    void shouldFilterByMissingActualStatus() {

        mockData();

        var report = service.findExceptions(
                "MISSING_ACTUAL", null
        );

        assertEquals(1, report.totalExceptions());
        assertEquals(
                "MISSING_ACTUAL",
                report.exceptions().get(0).status()
        );
    }

    // TC-RA-EXC-003
    @Test
    void shouldFilterByProduct() {

        mockData();

        var report = service.findExceptions(
                null, Product.SAVINGS
        );

        assertEquals(1, report.totalExceptions());
        assertEquals(
                Product.SAVINGS,
                report.exceptions().get(0).product()
        );
    }

    // TC-RA-EXC-004
    @Test
    void shouldApplyCombinedFilters() {

        mockData();

        var report = service.findExceptions(
                "NO_VALID_PRICE",
                Product.SAVINGS
        );

        assertEquals(1, report.totalExceptions());
        assertEquals(
                "NO_VALID_PRICE",
                report.exceptions().get(0).status()
        );
    }

    // TC-RA-EXC-005
    @Test
    void shouldRejectUnsupportedStatus() {

        assertThrows(
                IllegalArgumentException.class,
                () -> service.findExceptions("PASS", null)
        );

        verifyNoInteractions(results);
    }

    // TC-RA-EXC-006
    @Test
    void shouldHandleEmptyResults() {

        when(results.findAll()).thenReturn(List.of());

        var report = service.findExceptions(null, null);

        assertEquals(0, report.totalExceptions());
        assertTrue(report.exceptions().isEmpty());
    }
}
