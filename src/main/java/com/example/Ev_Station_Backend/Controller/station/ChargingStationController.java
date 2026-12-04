package com.example.Ev_Station_Backend.Controller.station;

import com.example.Ev_Station_Backend.dto.station.ChargingStationRequest;
import com.example.Ev_Station_Backend.dto.station.ChargingStationResponse;
import com.example.Ev_Station_Backend.entity.ChargingStation;
import com.example.Ev_Station_Backend.Service.station.ChargingStationService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Positive;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api/stations")
public class ChargingStationController {

    private final ChargingStationService chargingStationService;

    public ChargingStationController(ChargingStationService chargingStationService) {
        this.chargingStationService = chargingStationService;
    }

    // Create Station
    @PostMapping
    public ResponseEntity<ChargingStationResponse> createStation(
            @Valid @RequestBody ChargingStationRequest request) {

        ChargingStation savedStation =
                chargingStationService.createStation(request);

        return new ResponseEntity<>(
                convertToResponse(savedStation),
                HttpStatus.CREATED
        );
    }

    // Update Station
    @PutMapping("/{id}")
    public ResponseEntity<ChargingStationResponse> updateStation(
            @PathVariable Long id,
            @Valid @RequestBody ChargingStationRequest request) {

        ChargingStation updatedStation =
                chargingStationService.updateStation(id, request);

        return ResponseEntity.ok(convertToResponse(updatedStation));
    }

    // Get All Stations
    @GetMapping
    @Transactional(readOnly = true)
    public ResponseEntity<List<ChargingStationResponse>> getAllStations() {

        List<ChargingStation> stations =
                chargingStationService.getAllStations();

        List<ChargingStationResponse> response = stations.stream()
                .map(this::convertToResponse)
                .collect(Collectors.toList());

        return ResponseEntity.ok(response);
    }

    // Get Station By ID
    @GetMapping("/{id}")
    @Transactional(readOnly = true)
    public ResponseEntity<ChargingStationResponse> getStationById(
            @PathVariable Long id) {

        ChargingStation station =
                chargingStationService.getStationById(id);

        return ResponseEntity.ok(convertToResponse(station));
    }

    // Get Nearby Charging Stations
    @GetMapping("/nearby")
    @Transactional(readOnly = true)
    public ResponseEntity<List<ChargingStationResponse>> getNearbyStations(
            @RequestParam
            @DecimalMin(
                    value = "-90.0",
                    message = "Latitude must be between -90 and 90"
            )
            @DecimalMax(
                    value = "90.0",
                    message = "Latitude must be between -90 and 90"
            )
            Double latitude,

            @RequestParam
            @DecimalMin(
                    value = "-180.0",
                    message = "Longitude must be between -180 and 180"
            )
            @DecimalMax(
                    value = "180.0",
                    message = "Longitude must be between -180 and 180"
            )
            Double longitude,

            @RequestParam
            @Positive(
                    message = "Radius must be greater than 0"
            )
            @DecimalMax(
                    value = "100.0",
                    message = "Radius must not exceed 100 km"
            )
            Double radius) {

        List<ChargingStation> stations =
                chargingStationService.getNearbyStations(
                        latitude,
                        longitude,
                        radius
                );

        List<ChargingStationResponse> response = stations.stream()
                .map(this::convertToResponse)
                .collect(Collectors.toList());

        return ResponseEntity.ok(response);
    }

    // Delete Station
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteStation(
            @PathVariable Long id) {

        chargingStationService.deleteStation(id);

        return ResponseEntity.noContent().build();
    }

    // Entity → Response DTO
    private ChargingStationResponse convertToResponse(
            ChargingStation station) {
        return ChargingStationService.toResponse(station);
    }
}

