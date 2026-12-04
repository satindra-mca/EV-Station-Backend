package com.example.Ev_Station_Backend.Controller.admin;

import com.example.Ev_Station_Backend.Service.admin.AdminOwnerService;
import com.example.Ev_Station_Backend.dto.admin.AdminOwnerResponse;
import com.example.Ev_Station_Backend.dto.admin.OwnerCreateRequest;
import com.example.Ev_Station_Backend.entity.User;

import jakarta.validation.Valid;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/admin/owners")
public class AdminOwnerController {

    private final AdminOwnerService adminOwnerService;

    public AdminOwnerController(AdminOwnerService adminOwnerService) {
        this.adminOwnerService = adminOwnerService;
    }

    @GetMapping
    public ResponseEntity<List<AdminOwnerResponse>> getAllOwners() {
        return ResponseEntity.ok(adminOwnerService.getAllOwners());
    }

    @PostMapping
    public ResponseEntity<OwnerResponse> createOwner(
            @Valid @RequestBody OwnerCreateRequest request) {

        User owner = adminOwnerService.createOwner(request);

        OwnerResponse response = new OwnerResponse(
                owner.getId(),
                owner.getName(),
                owner.getEmail(),
                owner.getMobile(),
                owner.getRole()
        );

        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(response);
    }

    @PutMapping("/{ownerId}/station/{stationId}")
    public ResponseEntity<String> assignStationToOwner(
            @PathVariable Long ownerId,
            @PathVariable Long stationId) {

        adminOwnerService.assignStationToOwner(ownerId, stationId);

        return ResponseEntity.ok(
                "Charging station assigned to owner successfully"
        );
    }

    @DeleteMapping("/{ownerId}/station")
    public ResponseEntity<Void> unassignStationFromOwner(
            @PathVariable Long ownerId) {

        adminOwnerService.unassignStationFromOwner(ownerId);
        return ResponseEntity.noContent().build();
    }

    public record OwnerResponse(
            Long id,
            String name,
            String email,
            String mobile,
            com.example.Ev_Station_Backend.Enum.Role role
    ) {}
}
