package elin.le.giftly.user.service;

import tools.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.boot.DefaultApplicationArguments;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.DriverManagerDataSource;

import static org.junit.jupiter.api.Assertions.assertEquals;

class AdministrativeDataLoaderTest {

    @Test
    void loadsCurrentVietnameseAdministrativeDirectoryIdempotently() throws Exception {
        DriverManagerDataSource dataSource = new DriverManagerDataSource(
                "jdbc:h2:mem:administrative-directory-test;DB_CLOSE_DELAY=-1", "sa", "");
        JdbcTemplate jdbcTemplate = new JdbcTemplate(dataSource);
        jdbcTemplate.execute("""
                CREATE TABLE administrative_data_metadata (
                    id SMALLINT PRIMARY KEY,
                    data_version VARCHAR(20) NOT NULL,
                    data_through VARCHAR(20) NOT NULL
                )
                """);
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
        AdministrativeDataLoader loader = new AdministrativeDataLoader(jdbcTemplate, new ObjectMapper());
        DefaultApplicationArguments arguments = new DefaultApplicationArguments(new String[0]);

        loader.run(arguments);
        loader.run(arguments);

        assertEquals(34, jdbcTemplate.queryForObject("SELECT COUNT(*) FROM administrative_province", Integer.class));
        assertEquals(3321, jdbcTemplate.queryForObject("SELECT COUNT(*) FROM administrative_commune", Integer.class));
        assertEquals("TP. Hồ Chí Minh", jdbcTemplate.queryForObject(
                "SELECT name FROM administrative_province WHERE code = '79'", String.class));
        assertEquals(1, jdbcTemplate.queryForObject("SELECT COUNT(*) FROM administrative_data_metadata", Integer.class));
    }
}