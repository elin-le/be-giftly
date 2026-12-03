package elin.le.giftly.user.service;

import elin.le.giftly.exception.model.BadRequestException;
import elin.le.giftly.user.dto.CommuneResponse;
import elin.le.giftly.user.dto.ProvinceResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
public class AdministrativeLocationService {

    private final JdbcTemplate jdbcTemplate;

    @Transactional(readOnly = true)
    public List<ProvinceResponse> getProvinces() {
        return jdbcTemplate.query("""
                SELECT p.code, p.name, p.full_name, p.unit_type, COUNT(c.code) AS commune_count
                FROM administrative_province p
                LEFT JOIN administrative_commune c ON c.province_code = p.code
                GROUP BY p.code, p.name, p.full_name, p.unit_type
                ORDER BY p.name
                """, (rs, rowNum) -> new ProvinceResponse(
                rs.getString("code"),
                rs.getString("name"),
                rs.getString("full_name"),
                rs.getString("unit_type"),
                rs.getInt("commune_count")
        ));
    }

    @Transactional(readOnly = true)
    public List<CommuneResponse> getCommunes(String provinceCode) {
        requireProvince(provinceCode);
        return jdbcTemplate.query("""
                SELECT c.code, c.name, c.unit_type, c.province_code, p.name AS province_name, c.postal_code
                FROM administrative_commune c
                JOIN administrative_province p ON p.code = c.province_code
                WHERE c.province_code = ?
                ORDER BY c.name
                """, (rs, rowNum) -> new CommuneResponse(
                rs.getString("code"),
                rs.getString("name"),
                rs.getString("unit_type"),
                rs.getString("province_code"),
                rs.getString("province_name"),
                rs.getString("postal_code")
        ), provinceCode);
    }

    @Transactional(readOnly = true)
    public ProvinceDetails requireProvince(String provinceCode) {
        List<ProvinceDetails> provinces = jdbcTemplate.query("""
                SELECT code, name, full_name, unit_type
                FROM administrative_province
                WHERE code = ?
                """, (rs, rowNum) -> new ProvinceDetails(
                rs.getString("code"),
                rs.getString("name"),
                rs.getString("full_name"),
                rs.getString("unit_type")
        ), provinceCode);
        if (provinces.isEmpty()) {
            throw new BadRequestException("Unknown province code: " + provinceCode);
        }
        return provinces.getFirst();
    }

    @Transactional(readOnly = true)
    public CommuneDetails requireCommune(String provinceCode, String communeCode) {
        List<CommuneDetails> communes = jdbcTemplate.query("""
                SELECT code, province_code, name, unit_type
                FROM administrative_commune
                WHERE code = ? AND province_code = ?
                """, (rs, rowNum) -> new CommuneDetails(
                rs.getString("code"),
                rs.getString("province_code"),
                rs.getString("name"),
                rs.getString("unit_type")
        ), communeCode, provinceCode);
        if (communes.isEmpty()) {
            throw new BadRequestException("Commune code does not belong to province: " + communeCode);
        }
        return communes.getFirst();
    }

    public record ProvinceDetails(String code, String name, String fullName, String type) {}

    public record CommuneDetails(String code, String provinceCode, String name, String type) {}
}