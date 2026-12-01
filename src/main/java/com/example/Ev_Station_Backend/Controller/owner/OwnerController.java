package com.example.Ev_Station_Backend.Controller.owner;

import com.example.Ev_Station_Backend.Service.charger.ChargerPricingService;
import com.example.Ev_Station_Backend.Service.station.ChargingStationService;
import com.example.Ev_Station_Backend.dto.owner.ChargerPricingResponse;
import com.example.Ev_Station_Backend.dto.owner.StationResponse;
import com.example.Ev_Station_Backend.entity.ChargingStation;

import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/owner")
public class OwnerController {

    private final ChargingStationService chargingStationService;
    private final ChargerPricingService chargerPricingService;

    public OwnerController(
            ChargingStationService chargingStationService,
            ChargerPricingService chargerPricingService) {
        this.chargingStationService = chargingStationService;
        this.chargerPricingService = chargerPricingService;
    }

   

    @GetMapping("/station")
    public ResponseEntity<StationResponse> getMyStation(
            Authentication authentication) {

        String email = authentication.getName();

        ChargingStation station =
                chargingStationService.getOwnerStation(email);

        StationResponse response = StationResponse.from(station);

        return ResponseEntity.ok(response);
    }

    @GetMapping("/charger-pricing")
    public ResponseEntity<List<ChargerPricingResponse>> getChargerPricing() {
        return ResponseEntity.ok(
                chargerPricingService.getAllChargerPricing()
        );
    }

}
