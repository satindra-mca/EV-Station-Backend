package com.example.Ev_Station_Backend.Service.station;

import com.example.Ev_Station_Backend.Enum.Role;
import com.example.Ev_Station_Backend.Repository.BookingRepository;
import com.example.Ev_Station_Backend.Repository.ChargerRepository;
import com.example.Ev_Station_Backend.Repository.ChargingStationRepository;
import com.example.Ev_Station_Backend.Repository.FavouriteRepository;
import com.example.Ev_Station_Backend.Repository.UserRepository;
import com.example.Ev_Station_Backend.dto.station.ChargingStationRequest;
import com.example.Ev_Station_Backend.dto.station.ChargingStationResponse;
import com.example.Ev_Station_Backend.entity.ChargingStation;
import com.example.Ev_Station_Backend.entity.User;
import com.example.Ev_Station_Backend.exception.ResourceNotFoundException;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Locale;
import java.util.Set;

@Service
public class ChargingStationService {

    private static final Set<String> SUPPORTED_STATION_STATUSES =
            Set.of("ACTIVE", "INACTIVE");

    private final ChargingStationRepository chargingStationRepository;
    private final UserRepository userRepository;
    private final ChargerRepository chargerRepository;
    private final BookingRepository bookingRepository;
    private final FavouriteRepository favouriteRepository;

    public ChargingStationService(
            ChargingStationRepository chargingStationRepository,
            UserRepository userRepository,
            ChargerRepository chargerRepository,
            BookingRepository bookingRepository,
            FavouriteRepository favouriteRepository) {
        this.chargingStationRepository = chargingStationRepository;
        this.userRepository = userRepository;
        this.chargerRepository = chargerRepository;
        this.bookingRepository = bookingRepository;
        this.favouriteRepository = favouriteRepository;
    }

    @Transactional
    public ChargingStation saveStation(ChargingStation station) {
        return chargingStationRepository.save(station);
    }

    @Transactional
    public ChargingStation createStation(ChargingStationRequest request) {
        ChargingStation station = new ChargingStation();
        applyStationFields(station, request, true);
        station.setCreatedAt(LocalDateTime.now());
        station.setUpdatedAt(LocalDateTime.now());
        return chargingStationRepository.save(station);
    }

    @Transactional(isolation = Isolation.READ_COMMITTED)
    public ChargingStation updateStation(
            Long id,
            ChargingStationRequest request) {

        ChargingStation station = chargingStationRepository
                .findByIdForUpdate(id)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Charging station not found with ID: " + id
                ));

        applyStationFields(station, request, false);
        station.setUpdatedAt(LocalDateTime.now());
        return chargingStationRepository.save(station);
    }

    private void applyStationFields(
            ChargingStation station,
            ChargingStationRequest request,
            boolean isCreate) {

        String cpoName = trimOrEmpty(request.getCpoName());
        String govtPrivate = trimOrEmpty(request.getGovtPrivate());
        String state = trimOrEmpty(request.getState());
        String district = trimOrEmpty(request.getDistrict());
        String cityVillage = trimOrEmpty(request.getCityVillage());
        String location = trimOrEmpty(request.getLocation());

        if (cpoName.isEmpty() || govtPrivate.isEmpty() || state.isEmpty()
                || district.isEmpty() || cityVillage.isEmpty()
                || location.isEmpty()) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "All station location and operator fields are required"
            );
        }

        if ((request.getLatitude() == null) != (request.getLongitude() == null)) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Both latitude and longitude must be provided together"
            );
        }

        String normalizedStatus;
        String rawStatus = trimOrNull(request.getStatus());
        if (rawStatus == null) {
            normalizedStatus = isCreate
                    ? "ACTIVE"
                    : (station.getStatus() != null ? station.getStatus() : "ACTIVE");
        } else {
            normalizedStatus = rawStatus.toUpperCase(Locale.ROOT);
            if (!SUPPORTED_STATION_STATUSES.contains(normalizedStatus)) {
                throw new ResponseStatusException(
                        HttpStatus.BAD_REQUEST,
                        "Unsupported station status: " + rawStatus
                );
            }
        }

        station.setCpoName(cpoName);
        station.setGovtPrivate(govtPrivate);
        station.setState(state);
        station.setDistrict(district);
        station.setCityVillage(cityVillage);
        station.setLocation(location);
        station.setLatitude(request.getLatitude());
        station.setLongitude(request.getLongitude());
        station.setSource(
                trimOrNull(request.getSource()) != null
                        ? trimOrNull(request.getSource())
                        : (isCreate ? "ADMIN" : station.getSource())
        );
        station.setGooglePlaceId(trimOrNull(request.getGooglePlaceId()));
        station.setStatus(normalizedStatus);
    }

    private String trimOrEmpty(String value) {
        return value == null ? "" : value.trim();
    }

    private String trimOrNull(String value) {
        if (value == null) {
            return null;
        }
        String trimmed = value.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }

    @Transactional(readOnly = true)
    public List<ChargingStation> getAllStations() {
        return chargingStationRepository.findAll();
    }

    /**
     * Retrieves a charging station by its unique identifier.
     *
     * @param id charging station ID
     * @return matching charging station
     * @throws ResourceNotFoundException if the station does not exist
     */
    @Transactional(readOnly = true)
    public ChargingStation getStationById(Long id) {

        return chargingStationRepository.findById(id)
                .orElseThrow(() ->
                        new ResourceNotFoundException(
                                "Charging station not found with ID: " + id
                        ));
    }

    @Transactional(isolation = Isolation.READ_COMMITTED)
    public void deleteStation(Long id) {

        ChargingStation station = chargingStationRepository
                .findByIdForUpdate(id)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Charging station not found with ID: " + id
                ));

        if (station.getOwner() != null) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Cannot delete station while an owner is assigned. Unassign the owner first"
            );
        }

        if (bookingRepository.existsByConnectorChargerChargingStationId(id)) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Cannot delete station because booking records exist"
            );
        }

        if (chargerRepository.existsByChargingStationId(id)) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Cannot delete station while chargers exist. Delete chargers first"
            );
        }

        favouriteRepository.deleteByStationId(id);
        chargingStationRepository.delete(station);
    }

    @Transactional(readOnly = true)
    public List<ChargingStation> getNearbyStations(
            Double latitude,
            Double longitude,
            Double radius) {

        return chargingStationRepository.findNearbyStations(
                latitude,
                longitude,
                radius
        );
    }

    @Transactional(readOnly = true)
    public ChargingStation getOwnerStation(String email) {

        User owner = userRepository.findByEmail(email)
                .orElseThrow(() ->
                        new ResponseStatusException(
                                HttpStatus.NOT_FOUND,
                                "Owner account not found"));

        if (owner.getRole() != Role.OWNER) {
            throw new AccessDeniedException(
                    "Only owners can access this resource");
        }

        return chargingStationRepository.findByOwner_Id(owner.getId())
        .orElseThrow(() ->
                new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "No charging station assigned to this owner"));
    }

    public static ChargingStationResponse toResponse(ChargingStation station) {
        ChargingStationResponse response = new ChargingStationResponse();
        response.setId(station.getId());
        response.setCpoName(station.getCpoName());
        response.setGovtPrivate(station.getGovtPrivate());
        response.setState(station.getState());
        response.setDistrict(station.getDistrict());
        response.setCityVillage(station.getCityVillage());
        response.setLocation(station.getLocation());
        response.setLatitude(station.getLatitude());
        response.setLongitude(station.getLongitude());
        response.setSource(station.getSource());
        response.setGooglePlaceId(station.getGooglePlaceId());
        response.setStatus(station.getStatus());

        if (station.getOwner() != null) {
            response.setOwnerId(station.getOwner().getId());
            response.setOwnerName(station.getOwner().getName());
        }

        return response;
    }
}