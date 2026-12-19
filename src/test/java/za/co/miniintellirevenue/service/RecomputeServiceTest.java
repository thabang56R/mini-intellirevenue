package za.co.miniintellirevenue.service;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import za.co.miniintellirevenue.entity.ChargeRecord;
import za.co.miniintellirevenue.entity.Product;
import za.co.miniintellirevenue.entity.RecomputeResult;
import za.co.miniintellirevenue.repository.ChargeRecordRepository;
import za.co.miniintellirevenue.repository.RecomputeResultRepository;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class RecomputeServiceTest {

    @Mock
    private ChargeRecordRepository charges;

    @Mock
    private RecomputeResultRepository results;

    @Mock
    private PricingEngineService engine;

    @InjectMocks
    private RecomputeService service;

    private ChargeRecord charge(BigDecimal actual) {
        ChargeRecord c = new ChargeRecord();
        c.id = 101L;
        c.product = Product.PERSONAL_LOAN;
        c.amount = new BigDecimal("1000.00");
        c.actualCharged = actual;
        c.transactionDate = LocalDate.of(2026, 12, 19);
        c.glCode = "400001";
        return c;
    }

    private void mockExpected(BigDecimal expected) {
        when(engine.expected(
                eq(Product.PERSONAL_LOAN),
                eq(new BigDecimal("1000.00")),
                any(LocalDate.class)
        )).thenReturn(expected);
    }

    @Test
    void shouldDetectUndercharge() {
        ChargeRecord c = charge(new BigDecimal("20.00"));

        when(charges.findAll()).thenReturn(List.of(c));
        mockExpected(new BigDecimal("25.00"));

        var report = service.run();

        assertEquals(1, report.get("undercharges"));
        assertEquals(1, report.get("leaks"));
        assertEquals("LEAK", c.status);
        verify(results).save(argThat(r ->
                "UNDERCHARGE".equals(r.reason)
                        && new BigDecimal("5.00")
                        .compareTo(r.leakAmount) == 0
        ));
    }

    @Test
    void shouldDetectOvercharge() {
        ChargeRecord c = charge(new BigDecimal("30.00"));

        when(charges.findAll()).thenReturn(List.of(c));
        mockExpected(new BigDecimal("25.00"));

        var report = service.run();

        assertEquals(1, report.get("overcharges"));
        assertEquals(1, report.get("leaks"));
        assertEquals("LEAK", c.status);
        verify(results).save(argThat(r ->
                "OVERCHARGE".equals(r.reason)
                        && new BigDecimal("-5.00")
                        .compareTo(r.leakAmount) == 0
        ));
    }

    @Test
    void shouldPassCorrectCharge() {
        ChargeRecord c = charge(new BigDecimal("25.00"));

        when(charges.findAll()).thenReturn(List.of(c));
        mockExpected(new BigDecimal("25.00"));

        var report = service.run();

        assertEquals(1, report.get("passes"));
        assertEquals(0, report.get("leaks"));
        assertEquals("PASS", c.status);
    }

    @Test
    void shouldDetectMissingActual() {
        ChargeRecord c = charge(null);

        when(charges.findAll()).thenReturn(List.of(c));
        mockExpected(new BigDecimal("25.00"));

        var report = service.run();

        assertEquals(1, report.get("exceptions"));
        assertEquals("MISSING_ACTUAL", c.status);
        verify(results).save(argThat(r ->
                "MISSING_ACTUAL".equals(r.status)
        ));
    }

    @Test
    void shouldDetectMissingValidPrice() {
        ChargeRecord c = charge(new BigDecimal("20.00"));

        when(charges.findAll()).thenReturn(List.of(c));

        when(engine.expected(
                eq(Product.PERSONAL_LOAN),
                any(BigDecimal.class),
                any(LocalDate.class)
        )).thenThrow(new IllegalArgumentException(
                "No valid price configuration"
        ));

        var report = service.run();

        assertEquals(1, report.get("exceptions"));
        assertEquals("NO_VALID_PRICE", c.status);
        verify(results).save(argThat(r ->
                "NO_VALID_PRICE".equals(r.status)
        ));
    }

    private RecomputeResult result(
            Long id,
            Product product,
            String glCode,
            String status,
            String leakAmount) {

        RecomputeResult r = new RecomputeResult();
        r.id = id;
        r.product = product;
        r.glCode = glCode;
        r.status = status;
        r.leakAmount = new BigDecimal(leakAmount);
        return r;
    }

    @Test
    void shouldCalculateNetRevenueDifference() {
        when(results.findAll()).thenReturn(List.of(
                result(1L, Product.PERSONAL_LOAN,
                        "400001", "LEAK", "10.00"),
                result(2L, Product.PERSONAL_LOAN,
                        "400001", "LEAK", "-3.00")
        ));

        var summary = service.summary();

        assertEquals(
                0,
                new BigDecimal("7.00")
                        .compareTo((BigDecimal) summary.get("totalLeakAmount"))
        );

        assertEquals(
                0,
                new BigDecimal("10.00")
                        .compareTo((BigDecimal) summary.get("underchargeAmount"))
        );

        assertEquals(
                0,
                new BigDecimal("3.00")
                        .compareTo((BigDecimal) summary.get("overchargeAmount"))
        );
    }

    @Test
    void shouldCountUnderchargesAndOvercharges() {
        when(results.findAll()).thenReturn(List.of(
                result(1L, Product.PERSONAL_LOAN,
                        "400001", "LEAK", "10.00"),
                result(2L, Product.SAVINGS,
                        "400002", "LEAK", "-5.00"),
                result(3L, Product.CREDIT_CARD,
                        "400003", "PASS", "0.00")
        ));

        var summary = service.summary();

        assertEquals(2, summary.get("totalLeakCount"));
        assertEquals(1L, summary.get("underchargeCount"));
        assertEquals(1L, summary.get("overchargeCount"));
        assertEquals(3, summary.get("processed"));
    }

    @Test
    void shouldCountUnpricedTransactions() {
        when(results.findAll()).thenReturn(List.of(
                result(1L, Product.SAVINGS,
                        "400002", "NO_VALID_PRICE", "0.00"),
                result(2L, Product.CREDIT_CARD,
                        "400003", "PASS", "0.00")
        ));

        var summary = service.summary();

        assertEquals(1L, summary.get("unpricedCount"));
        assertEquals(0, summary.get("totalLeakCount"));
        assertEquals(2, summary.get("processed"));
    }

    @Test
    void shouldGroupLeakageByProductAndGl() {
        when(results.findAll()).thenReturn(List.of(
                result(1L, Product.PERSONAL_LOAN,
                        "400001", "LEAK", "10.00"),
                result(2L, Product.PERSONAL_LOAN,
                        "400001", "LEAK", "5.00"),
                result(3L, Product.SAVINGS,
                        "400002", "LEAK", "-2.00")
        ));

        var summary = service.summary();

        @SuppressWarnings("unchecked")
        var byProduct =
                (java.util.Map<String, BigDecimal>) summary.get("byProduct");

        @SuppressWarnings("unchecked")
        var byGl =
                (java.util.Map<String, BigDecimal>) summary.get("byGl");

        assertEquals(
                0,
                new BigDecimal("15.00")
                        .compareTo(byProduct.get("PERSONAL_LOAN"))
        );

        assertEquals(
                0,
                new BigDecimal("15.00")
                        .compareTo(byGl.get("400001"))
        );

        assertEquals(
                0,
                new BigDecimal("-2.00")
                        .compareTo(byProduct.get("SAVINGS"))
        );
    }
}
