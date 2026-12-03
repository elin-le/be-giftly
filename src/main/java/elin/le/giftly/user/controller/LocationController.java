package elin.le.giftly.user.controller;

import elin.le.giftly.common.dto.ApiResponse;
import elin.le.giftly.user.dto.CommuneResponse;
import elin.le.giftly.user.dto.ProvinceResponse;
import elin.le.giftly.user.service.AdministrativeLocationService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/locations")
@RequiredArgsConstructor
@Tag(name = "Administrative locations", description = "Current Vietnamese administrative directory")
public class LocationController {

    private final AdministrativeLocationService administrativeLocationService;

    @GetMapping("/provinces")
    @Operation(summary = "List provinces", description = "List the current province-level administrative units")
    public ResponseEntity<ApiResponse<List<ProvinceResponse>>> getProvinces() {
        return ResponseEntity.ok(ApiResponse.success(administrativeLocationService.getProvinces()));
    }

    @GetMapping("/provinces/{provinceCode}/communes")
    @Operation(summary = "List communes", description = "List current wards, communes, and special zones in a province")
    public ResponseEntity<ApiResponse<List<CommuneResponse>>> getCommunes(
            @PathVariable String provinceCode) {
        return ResponseEntity.ok(ApiResponse.success(
                administrativeLocationService.getCommunes(provinceCode)));
    }
}