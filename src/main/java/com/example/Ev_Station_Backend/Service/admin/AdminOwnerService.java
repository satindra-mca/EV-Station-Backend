package com.example.Ev_Station_Backend.Service.admin;

import com.example.Ev_Station_Backend.Enum.Role;
import com.example.Ev_Station_Backend.Repository.ChargingStationRepository;
import com.example.Ev_Station_Backend.Repository.UserRepository;
import com.example.Ev_Station_Backend.dto.admin.AdminOwnerResponse;
import com.example.Ev_Station_Backend.dto.admin.OwnerCreateRequest;
import com.example.Ev_Station_Backend.entity.ChargingStation;
import com.example.Ev_Station_Backend.entity.User;

import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

@Service
public class AdminOwnerService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final ChargingStationRepository chargingStationRepository;

    public AdminOwnerService(
            UserRepository userRepository,
            PasswordEncoder passwordEncoder,
            ChargingStationRepository chargingStationRepository) {

        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.chargingStationRepository = chargingStationRepository;
    }

    @Transactional
    public User createOwner(OwnerCreateRequest request) {

        String email = request.getEmail().trim();

        if (userRepository.existsByEmail(email)) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Email already registered"
            );
        }

        User owner = new User();

        owner.setName(request.getName().trim());
        owner.setEmail(email);
        owner.setMobile(request.getMobile().trim());
        owner.setPassword(
                passwordEncoder.encode(request.getPassword())
        );

        // Owner role is assigned by backend
        owner.setRole(Role.OWNER);
        owner.setAuthProvider("LOCAL");

        return userRepository.save(owner);
    }

    @Transactional(readOnly = true)
    public List<AdminOwnerResponse> getAllOwners() {

        List<User> owners =
                userRepository.findAllByRoleOrderByIdAsc(Role.OWNER);

        Map<Long, ChargingStation> stationByOwnerId = new HashMap<>();
        for (ChargingStation station :
                chargingStationRepository.findAllByOwnerIsNotNull()) {
            if (station.getOwner() != null) {
                stationByOwnerId.put(station.getOwner().getId(), station);
            }
        }

        return owners.stream()
                .map(owner -> {
                    ChargingStation assigned =
                            stationByOwnerId.get(owner.getId());
                    return new AdminOwnerResponse(
                            owner.getId(),
                            owner.getName(),
                            owner.getEmail(),
                            owner.getMobile(),
                            owner.getRole(),
                            assigned != null ? assigned.getId() : null,
                            assigned != null ? assigned.getCpoName() : null,
                            assigned != null ? assigned.getCityVillage() : null
                    );
                })
                .toList();
    }

    /**
     * Locks owner first and station second to enforce single-station-per-owner
     * uniqueness safely under concurrent requests.
     */
    @Transactional(isolation = Isolation.READ_COMMITTED)
    public ChargingStation assignStationToOwner(Long ownerId, Long stationId) {

        if (ownerId == null || ownerId <= 0) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Valid owner ID is required"
            );
        }
        if (stationId == null || stationId <= 0) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Valid station ID is required"
            );
        }

        User owner = userRepository.findByIdForUpdate(ownerId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Owner not found"
                ));

        if (owner.getRole() != Role.OWNER) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "User is not an OWNER"
            );
        }

        ChargingStation station = chargingStationRepository
                .findByIdForUpdate(stationId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Charging station not found"
                ));

        Optional<ChargingStation> existingStation =
                chargingStationRepository.findByOwner_Id(ownerId);

        // An owner can have only one station.
        if (existingStation.isPresent()
                && !existingStation.get().getId().equals(stationId)) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "This owner already has another charging station"
            );
        }

        // A station already assigned to another owner cannot be reassigned.
        if (station.getOwner() != null
                && !station.getOwner().getId().equals(ownerId)) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "This station is already assigned to another owner"
            );
        }

        station.setOwner(owner);
        return chargingStationRepository.save(station);
    }

    @Transactional(isolation = Isolation.READ_COMMITTED)
    public void unassignStationFromOwner(Long ownerId) {

        if (ownerId == null || ownerId <= 0) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Valid owner ID is required"
            );
        }

        User owner = userRepository.findByIdForUpdate(ownerId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Owner not found"
                ));

        if (owner.getRole() != Role.OWNER) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "User is not an OWNER"
            );
        }

        ChargingStation assignedStation = chargingStationRepository
                .findByOwner_Id(ownerId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "No charging station assigned to this owner"
                ));

        ChargingStation lockedStation = chargingStationRepository
                .findByIdForUpdate(assignedStation.getId())
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Charging station not found"
                ));

        lockedStation.setOwner(null);
        chargingStationRepository.save(lockedStation);
    }
}