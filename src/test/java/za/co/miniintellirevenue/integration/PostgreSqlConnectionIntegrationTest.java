package za.co.miniintellirevenue.integration;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.sql.Connection;

import javax.sql.DataSource;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

import za.co.miniintellirevenue.Application;

@SpringBootTest(classes = Application.class)
@ActiveProfiles("integration")
class PostgreSqlConnectionIntegrationTest {

    @Autowired
    private DataSource dataSource;

    @Test
    void shouldConnectToDedicatedPostgreSqlTestDatabase() throws Exception {
        try (Connection connection = dataSource.getConnection()) {

            assertTrue(
                connection.getMetaData()
                    .getDatabaseProductName()
                    .toLowerCase()
                    .contains("postgresql")
            );

            try (var statement = connection.createStatement();
                 var result = statement.executeQuery(
                     "SELECT current_database()"
                 )) {

                assertTrue(result.next());

                assertEquals(
                    "mini_intellirevenue_test",
                    result.getString(1)
                );
            }
        }
    }
}
