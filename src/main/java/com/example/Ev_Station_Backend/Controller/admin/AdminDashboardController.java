package com.example.Ev_Station_Backend.Controller.admin;

import com.example.Ev_Station_Backend.Service.admin.AdminDashboardService;
import com.example.Ev_Station_Backend.Service.charger.ChargerPricingService;
import com.example.Ev_Station_Backend.dto.admin.AdminDashboardResponse;
import com.example.Ev_Station_Backend.dto.owner.ChargerPricingResponse;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/admin")
public class AdminDashboardController {

    private final AdminDashboardService adminDashboardService;
    private final ChargerPricingService chargerPricingService;

    public AdminDashboardController(
            AdminDashboardService adminDashboardService,
            ChargerPricingService chargerPricingService) {
        this.adminDashboardService = adminDashboardService;
        this.chargerPricingService = chargerPricingService;
    }

    @GetMapping("/dashboard")
    public ResponseEntity<AdminDashboardResponse> getDashboardStats() {
        return ResponseEntity.ok(adminDashboardService.getDashboardStats());
    }

    @GetMapping("/charger-pricing")
    public ResponseEntity<List<ChargerPricingResponse>> getChargerPricing() {
        return ResponseEntity.ok(chargerPricingService.getAllChargerPricing());
    }
}
