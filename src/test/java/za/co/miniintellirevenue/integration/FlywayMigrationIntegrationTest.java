package za.co.miniintellirevenue.integration;

import org.flywaydb.core.Flyway;
import org.junit.jupiter.api.Test;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.ResultSet;
import java.sql.Statement;
import java.util.HashSet;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

class FlywayMigrationIntegrationTest {

    private static final String DATABASE =
            "mini_intellirevenue_flyway_ci";

    private static final String URL =
            "jdbc:postgresql://localhost:5432/" + DATABASE;

    private static final Set<String> EXPECTED_TABLES = Set.of(
            "charge_record",
            "customer_pricing_data",
            "investigation_audit",
            "investigation_cases",
            "ml_model_snapshot",
            "price_config",
            "recompute_result"
    );

    @Test
    void flywayShouldCreateInitialSchema() throws Exception {

        String username = System.getenv()
                .getOrDefault("DB_USER", "postgres");

        String password = System.getenv("DB_PASSWORD");

        assertNotNull(password, "DB_PASSWORD is required");

        try (Connection connection =
                     DriverManager.getConnection(URL, username, password)) {

            assertEquals(
                    DATABASE,
                    connection.getCatalog(),
                    "Unexpected database. Migration refused."
            );

            Set<String> existingTables = readTables(connection);

            if (!existingTables.isEmpty()) {

                Set<String> expectedExisting = new HashSet<>(EXPECTED_TABLES);
                expectedExisting.add("flyway_schema_history");

                boolean hasV2Table =
                        existingTables.contains("recompute_result_history");

                if (hasV2Table) {
                    expectedExisting.add("recompute_result_history");
                }

                assertEquals(
                        expectedExisting,
                        existingTables,
                        "Unexpected tables found in Flyway CI database"
                );

                assertEquals(
                        1,
                        countSuccessfulV1(connection),
                        "Existing database must have a successful V1 migration"
                );
            }
        }

        Flyway flyway = Flyway.configure()
                .dataSource(URL, username, password)
                .locations("classpath:db/migration")
                .baselineOnMigrate(false)
                .load();

        flyway.migrate();

        try (Connection connection =
                     DriverManager.getConnection(URL, username, password)) {

            assertEquals(DATABASE, connection.getCatalog());

            Set<String> expected = new HashSet<>(EXPECTED_TABLES);
            expected.add("recompute_result_history");
            expected.add("flyway_schema_history");

            assertEquals(
                    expected,
                    readTables(connection),
                    "Database tables do not match expected schema"
            );

            assertEquals(
                    1,
                    countSuccessfulV1(connection),
                    "Flyway V1 migration history is invalid"
            );

            try (Statement statement = connection.createStatement();
                 ResultSet result = statement.executeQuery(
                         "SELECT COUNT(*) FROM public.flyway_schema_history " +
                         "WHERE version = '2' AND type = 'SQL' AND success = true")) {

                assertTrue(result.next());
                assertEquals(1, result.getInt(1),
                        "Flyway V2 migration must succeed");
            }
        }
    }

    private Set<String> readTables(Connection connection) throws Exception {

        Set<String> tables = new HashSet<>();

        try (Statement statement = connection.createStatement();
             ResultSet result = statement.executeQuery(
                     "SELECT table_name " +
                     "FROM information_schema.tables " +
                     "WHERE table_schema = 'public'")) {

            while (result.next()) {
                tables.add(result.getString(1));
            }
        }

        return tables;
    }

    private int countSuccessfulV1(Connection connection) throws Exception {

        try (Statement statement = connection.createStatement();
             ResultSet result = statement.executeQuery(
                     "SELECT COUNT(*) " +
                     "FROM public.flyway_schema_history " +
                     "WHERE version = '1' " +
                     "AND type = 'SQL' " +
                     "AND success = true")) {

            assertTrue(result.next());
            return result.getInt(1);
        }
    }
}