package za.co.miniintellirevenue.integration;

import static org.junit.jupiter.api.Assertions.*;

import java.math.BigDecimal;
import java.sql.Connection;
import java.time.LocalDate;

import javax.sql.DataSource;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.boot.test.autoconfigure.jdbc.AutoConfigureTestDatabase;
import org.springframework.test.context.ActiveProfiles;

import za.co.miniintellirevenue.entity.PriceConfig;
import za.co.miniintellirevenue.entity.Product;
import za.co.miniintellirevenue.repository.PriceConfigRepository;

@DataJpaTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@ActiveProfiles("integration")
class PriceConfigRepositoryIntegrationTest {

    @Autowired
    private PriceConfigRepository repository;

    @Autowired
    private DataSource dataSource;

    @Test
    void shouldSaveAndRetrievePricingConfiguration() throws Exception {

        // Safety check: verify the actual database before writing.
        try (Connection connection = dataSource.getConnection();
             var statement = connection.createStatement();
             var result = statement.executeQuery(
                 "SELECT current_database()"
             )) {

            assertTrue(result.next());

            assertEquals(
                "mini_intellirevenue_test",
                result.getString(1)
            );
        }

        PriceConfig config = new PriceConfig();

        config.product = Product.PERSONAL_LOAN;
        config.rate = new BigDecimal("0.02500000");
        config.fee = new BigDecimal("5.00");
        config.minFee = new BigDecimal("2.00");
        config.maxFee = new BigDecimal("100.00");
        config.regulatorCap = new BigDecimal("150.00");
        config.effectiveDate = LocalDate.of(2027, 1, 1);
        config.expiryDate = LocalDate.of(2027, 12, 31);
        config.glCode = "400001";
        config.isActive = true;
        config.createdBy = "INTEGRATION_TEST";
        config.versionNumber = 1;

        PriceConfig saved = repository.saveAndFlush(config);

        assertNotNull(saved.id);

        PriceConfig retrieved = repository
            .findById(saved.id)
            .orElseThrow();

        assertEquals(
            Product.PERSONAL_LOAN,
            retrieved.product
        );

        assertEquals(
            0,
            new BigDecimal("0.02500000")
                .compareTo(retrieved.rate)
        );

        assertEquals("400001", retrieved.glCode);

        assertTrue(retrieved.isActive);

        assertNotNull(retrieved.createdAt);

        assertTrue(
            repository.existsByProductAndEffectiveDateAndIsActiveTrue(
                Product.PERSONAL_LOAN,
                LocalDate.of(2027, 1, 1)
            )
        );

        assertFalse(
            repository.findByProductOrderByVersionNumberDesc(
                Product.PERSONAL_LOAN
            ).isEmpty()
        );
    }
}

