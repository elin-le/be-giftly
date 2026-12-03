package elin.le.giftly.user.service;

import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.core.io.ClassPathResource;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

@Component
@RequiredArgsConstructor
@ConditionalOnProperty(prefix = "app.administrative-data", name = "enabled", havingValue = "true", matchIfMissing = true)
public class AdministrativeDataLoader implements ApplicationRunner {

    private final JdbcTemplate jdbcTemplate;
    private final ObjectMapper objectMapper;

    @Override
    @Transactional
    public void run(ApplicationArguments args) throws IOException {
        JsonNode provinceData = readData("administrative-data/provinces.json");
        JsonNode communeData = readData("administrative-data/communes.json");
        String version = provinceData.path("ngay").asText();
        String dataThrough = provinceData.path("du_lieu_den").asText();
        List<JsonNode> provinces = rows(provinceData);
        List<JsonNode> communes = rows(communeData);

        String existingVersion = jdbcTemplate.query(
                "SELECT data_version FROM administrative_data_metadata WHERE id = 1",
                rs -> rs.next() ? rs.getString("data_version") : null);
        Integer provinceCount = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM administrative_province", Integer.class);
        Integer communeCount = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM administrative_commune", Integer.class);
        if (version.equals(existingVersion)
                && provinceCount == provinces.size()
                && communeCount == communes.size()) {
            return;
        }

        jdbcTemplate.update("DELETE FROM administrative_commune");
        jdbcTemplate.update("DELETE FROM administrative_province");
        jdbcTemplate.batchUpdate("""
                INSERT INTO administrative_province (code, name, full_name, unit_type)
                VALUES (?, ?, ?, ?)
                """, provinces, 500, (statement, row) -> {
            statement.setString(1, row.path("ma_tinh").asText());
            statement.setString(2, row.path("ten").asText());
            statement.setString(3, row.path("ten_day_du").asText());
            statement.setString(4, row.path("loai").asText());
        });
        jdbcTemplate.batchUpdate("""
                INSERT INTO administrative_commune (code, province_code, name, unit_type, postal_code)
                VALUES (?, ?, ?, ?, ?)
                """, communes, 500, (statement, row) -> {
            statement.setString(1, row.path("ma_xa").asText());
            statement.setString(2, row.path("ma_tinh").asText());
            statement.setString(3, row.path("ten").asText());
            statement.setString(4, row.path("loai").asText());
            String postalCode = row.path("ma_buu_chinh").asText(null);
            if (postalCode == null || postalCode.isBlank()) {
                statement.setNull(5, java.sql.Types.VARCHAR);
            } else {
                statement.setString(5, postalCode);
            }
        });
        jdbcTemplate.update("DELETE FROM administrative_data_metadata WHERE id = 1");
        jdbcTemplate.update("""
                INSERT INTO administrative_data_metadata (id, data_version, data_through)
                VALUES (1, ?, ?)
                """, version, dataThrough);
    }

    private JsonNode readData(String path) throws IOException {
        try (var inputStream = new ClassPathResource(path).getInputStream()) {
            return objectMapper.readTree(inputStream);
        }
    }

    private List<JsonNode> rows(JsonNode root) {
        List<JsonNode> rows = new ArrayList<>();
        root.path("dong").forEach(rows::add);
        return rows;
    }
}