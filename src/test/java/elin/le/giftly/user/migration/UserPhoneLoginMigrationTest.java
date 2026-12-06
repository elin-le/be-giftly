package elin.le.giftly.user.migration;

import org.junit.jupiter.api.Test;

import java.nio.charset.StandardCharsets;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

class UserPhoneLoginMigrationTest {

    @Test
    void makesEmailOptionalBackfillsUsernameAndEnforcesUniquePhones() throws Exception {
        String databaseName = "user_phone_login_" + UUID.randomUUID().toString().replace("-", "");
        try (Connection connection = DriverManager.getConnection(
                "jdbc:h2:mem:" + databaseName + ";MODE=PostgreSQL")) {
            try (Statement statement = connection.createStatement()) {
                statement.execute("CREATE TABLE \"user\" (id UUID PRIMARY KEY, email VARCHAR(255) NOT NULL UNIQUE, "
                        + "full_name VARCHAR(255) NOT NULL, password VARCHAR(255) NOT NULL, phone VARCHAR(50), "
                        + "status VARCHAR(20) NOT NULL)");
            }
            UUID existingId = UUID.randomUUID();
            insertUser(connection, existingId, "old@example.test", "Existing Customer", "0900000001");
            runMigration(connection);

            try (PreparedStatement statement = connection.prepareStatement(
                    "SELECT username FROM \"user\" WHERE id = ?")) {
                statement.setObject(1, existingId);
                try (ResultSet result = statement.executeQuery()) {
                    result.next();
                    assertEquals("Existing Customer", result.getString("username"));
                }
            }

            UUID noEmailId = UUID.randomUUID();
            insertUser(connection, noEmailId, null, "No Email Customer", "0900000002");
            try (PreparedStatement statement = connection.prepareStatement(
                    "SELECT email FROM \"user\" WHERE id = ?")) {
                statement.setObject(1, noEmailId);
                try (ResultSet result = statement.executeQuery()) {
                    result.next();
                    assertNull(result.getString("email"));
                }
            }
            assertThrows(SQLException.class,
                    () -> insertUser(connection, UUID.randomUUID(), null, "Duplicate Phone", "0900000002"));
        }
    }

    private void insertUser(Connection connection, UUID id, String email, String name, String phone) throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement(
                "INSERT INTO \"user\" (id, email, full_name, password, phone, status) VALUES (?, ?, ?, ?, ?, ?)")) {
            statement.setObject(1, id);
            statement.setString(2, email);
            statement.setString(3, name);
            statement.setString(4, "hash");
            statement.setString(5, phone);
            statement.setString(6, "ACTIVE");
            statement.executeUpdate();
        }
    }

    private void runMigration(Connection connection) throws Exception {
        String migration;
        try (var input = getClass().getResourceAsStream(
                "/db/migration/V28__make_phone_primary_and_email_optional.sql")) {
            if (input == null) {
                throw new IllegalStateException("User phone login migration resource not found");
            }
            migration = new String(input.readAllBytes(), StandardCharsets.UTF_8);
        }
        try (Statement statement = connection.createStatement()) {
            for (String command : migration.split(";")) {
                if (!command.isBlank()) {
                    statement.execute(command);
                }
            }
        }
    }
}