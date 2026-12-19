package za.co.miniintellirevenue.service;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import za.co.miniintellirevenue.entity.ChargeRecord;
import za.co.miniintellirevenue.repository.ChargeRecordRepository;

import java.math.BigDecimal;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class GlCompletenessServiceTest {

    @Mock
    private ChargeRecordRepository charges;

    @InjectMocks
    private GlCompletenessService service;

    private ChargeRecord charge(
            String glCode,
            String expected,
            String actual) {

        ChargeRecord c = new ChargeRecord();
        c.glCode = glCode;
        c.expectedCharge = expected == null
                ? null
                : new BigDecimal(expected);
        c.actualCharged = actual == null
                ? null
                : new BigDecimal(actual);
        return c;
    }

    @Test
    void shouldPassMatchingGlTotals() {
        when(charges.findAll()).thenReturn(List.of(
                charge("400001", "25.00", "25.00")
        ));

        var checks = service.check();

        assertEquals(1, checks.size());
        assertEquals("PASS", checks.get(0).status());
        assertEquals(
                0,
                BigDecimal.ZERO.compareTo(checks.get(0).gap())
        );
    }

    @Test
    void shouldDetectGlGap() {
        when(charges.findAll()).thenReturn(List.of(
                charge("400001", "25.00", "20.00")
        ));

        var checks = service.check();

        assertEquals("GAP", checks.get(0).status());
        assertEquals(
                0,
                new BigDecimal("5.00")
                        .compareTo(checks.get(0).gap())
        );
    }

    @Test
    void shouldAggregateTransactionsByGlCode() {
        when(charges.findAll()).thenReturn(List.of(
                charge("400001", "25.00", "20.00"),
                charge("400001", "15.00", "15.00"),
                charge("400002", "10.00", "10.00")
        ));

        var checks = service.check();

        assertEquals(2, checks.size());

        var first = checks.get(0);

        assertEquals("400001", first.glCode());
        assertEquals(
                0,
                new BigDecimal("40.00")
                        .compareTo(first.expectedTotal())
        );
        assertEquals(
                0,
                new BigDecimal("35.00")
                        .compareTo(first.actualTotal())
        );
        assertEquals("GAP", first.status());
    }

    @Test
    void shouldHandleMissingChargeValues() {
        when(charges.findAll()).thenReturn(List.of(
                charge("400001", "25.00", null),
                charge("400001", null, "10.00")
        ));

        var checks = service.check();

        assertEquals(1, checks.size());
        assertEquals(
                0,
                new BigDecimal("15.00")
                        .compareTo(checks.get(0).gap())
        );
        assertEquals("GAP", checks.get(0).status());
    }

    @Test
    void shouldIgnoreTransactionsWithoutGlCode() {
        when(charges.findAll()).thenReturn(List.of(
                charge(null, "100.00", "50.00"),
                charge("400001", "20.00", "20.00")
        ));

        var checks = service.check();

        assertEquals(1, checks.size());
        assertEquals("400001", checks.get(0).glCode());
        assertEquals("PASS", checks.get(0).status());
    }
}