package elin.le.giftly.giftbox.migration;

import org.junit.jupiter.api.Test;

import java.nio.charset.StandardCharsets;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

class PurchasedGiftBoxMigrationTest {

    @Test
    void addsNullablePurchasedAtForExistingGiftBoxConfigs() throws Exception {
        String databaseName = "purchased_gift_box_" + UUID.randomUUID().toString().replace("-", "");
        try (Connection connection = DriverManager.getConnection(
                "jdbc:h2:mem:" + databaseName + ";MODE=PostgreSQL")) {
            try (Statement statement = connection.createStatement()) {
                statement.execute("CREATE TABLE gift_box_config (id UUID PRIMARY KEY, user_id UUID NOT NULL)");
            }

            UUID configId = UUID.randomUUID();
            UUID userId = UUID.randomUUID();
            assertThrows(SQLException.class, () -> insertConfig(connection, configId, userId));

            runColumnMigration(connection);

            assertDoesNotThrow(() -> insertConfig(connection, configId, userId));
            try (PreparedStatement statement = connection.prepareStatement(
                    "SELECT purchased_at FROM gift_box_config WHERE id = ?")) {
                statement.setObject(1, configId);
                try (ResultSet result = statement.executeQuery()) {
                    result.next();
                    assertNull(result.getTimestamp("purchased_at"));
                }
            }
        }
    }

    private void insertConfig(Connection connection, UUID configId, UUID userId) throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement(
                "INSERT INTO gift_box_config (id, user_id, purchased_at) VALUES (?, ?, NULL)")) {
            statement.setObject(1, configId);
            statement.setObject(2, userId);
            statement.executeUpdate();
        }
    }

    private void runColumnMigration(Connection connection) throws Exception {
        String migration;
        try (var input = getClass().getResourceAsStream(
                "/db/migration/V27__track_purchased_custom_gift_boxes.sql")) {
            if (input == null) {
                throw new IllegalStateException("Purchased gift box migration resource not found");
            }
            migration = new String(input.readAllBytes(), StandardCharsets.UTF_8);
        }
        try (Statement statement = connection.createStatement()) {
            statement.execute(migration.split(";")[0]);
        }
    }
}