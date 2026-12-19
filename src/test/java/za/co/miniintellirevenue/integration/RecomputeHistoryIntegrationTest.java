package za.co.miniintellirevenue.integration;

import static org.junit.jupiter.api.Assertions.*;

import java.math.BigDecimal;
import java.sql.Connection;
import java.time.LocalDate;

import javax.sql.DataSource;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.BeforeEach;
import org.springframework.boot.test.mock.mockito.SpyBean;
import za.co.miniintellirevenue.service.PricingEngineService;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

import za.co.miniintellirevenue.Application;
import za.co.miniintellirevenue.entity.*;
import za.co.miniintellirevenue.repository.*;
import za.co.miniintellirevenue.service.RecomputeService;

@SpringBootTest(classes = Application.class)
@ActiveProfiles("integration")
class RecomputeHistoryIntegrationTest {

    @Autowired
    private DataSource dataSource;

    @Autowired
    private ChargeRecordRepository charges;

    @Autowired
    private RecomputeResultRepository results;

    @Autowired
    private RecomputeResultHistoryRepository history;

    @Autowired
    private PriceConfigRepository prices;

    @Autowired
    private RecomputeService service;

    @SpyBean
    private PricingEngineService pricingEngine;

    @BeforeEach
    void cleanTestData() {
        history.deleteAllInBatch();
        results.deleteAllInBatch();
        charges.deleteAllInBatch();
        prices.deleteAllInBatch();
    }

    private void verifyDatabase() throws Exception {
        try (Connection connection = dataSource.getConnection();
             var statement = connection.createStatement();
             var result = statement.executeQuery(
                     "SELECT current_database()")) {

            assertTrue(result.next());
            assertEquals("mini_intellirevenue_test", result.getString(1));
        }
    }

    private void seedPricingAndCharge() {

        PriceConfig config = new PriceConfig();
        config.product = Product.PERSONAL_LOAN;
        config.rate = new BigDecimal("0.02000000");
        config.fee = new BigDecimal("5.00");
        config.minFee = new BigDecimal("0.00");
        config.maxFee = new BigDecimal("100.00");
        config.regulatorCap = new BigDecimal("100.00");
        config.effectiveDate = LocalDate.of(2026, 1, 1);
        config.expiryDate = LocalDate.of(2027, 12, 31);
        config.glCode = "400001";
        config.isActive = true;
        config.createdBy = "HISTORY_INTEGRATION_TEST";
        config.versionNumber = 1;

        prices.saveAndFlush(config);

        ChargeRecord charge = new ChargeRecord();
        charge.customerId = "HISTORY_TEST_101";
        charge.product = Product.PERSONAL_LOAN;
        charge.amount = new BigDecimal("1000.00");
        charge.actualCharged = new BigDecimal("20.00");
        charge.transactionDate = LocalDate.of(2026, 12, 19);
        charge.glCode = "400001";
        charge.status = "NEW";

        charges.saveAndFlush(charge);
    }

    @Test
    void shouldPreserveHistoryAndReportCurrentResultsOnly()
            throws Exception {

        verifyDatabase();
        seedPricingAndCharge();

        var first = service.run();

        assertEquals(1, first.get("processed"));
        assertEquals(1L, results.count());
        assertEquals(0L, history.count());

        var second = service.run();

        assertEquals(1, second.get("processed"));
        assertEquals(1L, results.count());
        assertEquals(1L, history.count());

        RecomputeResultHistory archived =
                history.findAll().get(0);

        assertEquals("LEAK", archived.status);
        assertEquals("UNDERCHARGE", archived.reason);
        assertEquals(
                0,
                new BigDecimal("5.00")
                        .compareTo(archived.leakAmount)
        );

        var summary = service.summary();

        assertEquals(1, summary.get("processed"));
        assertEquals(1, summary.get("totalLeakCount"));

        assertEquals(
                0,
                new BigDecimal("5.00")
                        .compareTo(
                                (BigDecimal) summary.get("totalLeakAmount")
                        )
        );
    }

    @Test
    void shouldRollbackHistoryWhenReconciliationFails()
            throws Exception {

        verifyDatabase();
        seedPricingAndCharge();

        service.run();

        assertEquals(1L, results.count());
        assertEquals(0L, history.count());

        Long originalId = results.findAll().get(0).id;

        // Simulate an unexpected failure after archiving begins.
        // IllegalStateException is not swallowed by RecomputeService.
        doThrow(new IllegalStateException("Simulated pricing failure"))
                .when(pricingEngine)
                .expected(any(), any(), any());

        assertThrows(
                IllegalStateException.class,
                () -> service.run()
        );

        assertEquals(
                1L,
                results.count(),
                "Original current result must survive rollback"
        );

        assertEquals(
                0L,
                history.count(),
                "Archive insert must roll back"
        );

        assertEquals(
                originalId,
                results.findAll().get(0).id,
                "Original result ID must be preserved"
        );
    }
}
