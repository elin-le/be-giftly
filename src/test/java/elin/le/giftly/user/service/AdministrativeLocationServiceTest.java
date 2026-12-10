package elin.le.giftly.user.service;

import elin.le.giftly.exception.model.BadRequestException;
import org.junit.jupiter.api.Test;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.DriverManagerDataSource;

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class AdministrativeLocationServiceTest {

    @Test
    void mapsLocationQueriesAndRejectsUnknownOrMismatchedCodes() {
        JdbcTemplate jdbcTemplate = createLocationDatabase();
        AdministrativeLocationService service = new AdministrativeLocationService(jdbcTemplate);

        var provinces = service.getProvinces();
        var communes = service.getCommunes("79");
        var province = service.requireProvince("79");
        var commune = service.requireCommune("79", "00001");

        assertEquals(1, provinces.size());
        assertEquals("79", provinces.getFirst().code());
        assertEquals("Thành phố Hồ Chí Minh", provinces.getFirst().fullName());
        assertEquals(2, provinces.getFirst().communeCount());
        assertEquals(2, communes.size());
        assertEquals("00001", communes.getFirst().code());
        assertEquals("TP. Hồ Chí Minh", communes.getFirst().provinceName());
        assertEquals("70000", communes.getFirst().postalCode());
        assertEquals("Thành phố", province.type());
        assertEquals("Phường", commune.type());
        assertEquals("79", commune.provinceCode());

        assertThrows(BadRequestException.class, () -> service.requireProvince("99"));
        assertThrows(BadRequestException.class, () -> service.getCommunes("99"));
        assertThrows(BadRequestException.class, () -> service.requireCommune("01", "00001"));
    }

    private JdbcTemplate createLocationDatabase() {
        DriverManagerDataSource dataSource = new DriverManagerDataSource(
                "jdbc:h2:mem:administrative-locations-" + UUID.randomUUID() + ";DB_CLOSE_DELAY=-1", "sa", "");
        JdbcTemplate jdbcTemplate = new JdbcTemplate(dataSource);
        jdbcTemplate.execute("""
                CREATE TABLE administrative_province (
                    code VARCHAR(2) PRIMARY KEY,
                    name VARCHAR(150) NOT NULL,
                    full_name VARCHAR(200) NOT NULL,
                    unit_type VARCHAR(30) NOT NULL
                )
                """);
        jdbcTemplate.execute("""
                CREATE TABLE administrative_commune (
                    code VARCHAR(5) PRIMARY KEY,
                    province_code VARCHAR(2) NOT NULL,
                    name VARCHAR(150) NOT NULL,
                    unit_type VARCHAR(30) NOT NULL,
                    postal_code VARCHAR(10),
                    FOREIGN KEY (province_code) REFERENCES administrative_province(code)
                )
                """);
        jdbcTemplate.update("INSERT INTO administrative_province VALUES (?, ?, ?, ?)",
                "79", "TP. Hồ Chí Minh", "Thành phố Hồ Chí Minh", "Thành phố");
        jdbcTemplate.update("INSERT INTO administrative_commune VALUES (?, ?, ?, ?, ?)",
                "00001", "79", "Phường Bến Nghé", "Phường", "70000");
        jdbcTemplate.update("INSERT INTO administrative_commune VALUES (?, ?, ?, ?, ?)",
                "00002", "79", "Phường Bến Thành", "Phường", "70001");
        return jdbcTemplate;
    }
}