
package com.example.Ev_Station_Backend.Service.owner;

import com.example.Ev_Station_Backend.Enum.Role;
import com.example.Ev_Station_Backend.Repository.BookingRepository;
import com.example.Ev_Station_Backend.Repository.ChargerRepository;
import com.example.Ev_Station_Backend.Repository.ChargingStationRepository;
import com.example.Ev_Station_Backend.Repository.ConnectorRepository;
import com.example.Ev_Station_Backend.Repository.UserRepository;
import com.example.Ev_Station_Backend.dto.connector.ConnectorRequest;
import com.example.Ev_Station_Backend.dto.owner.OwnerConnectorResponse;
import com.example.Ev_Station_Backend.entity.Charger;
import com.example.Ev_Station_Backend.entity.ChargingStation;
import com.example.Ev_Station_Backend.entity.Connector;
import com.example.Ev_Station_Backend.entity.User;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.transaction.annotation.Isolation;

import java.util.List;
import java.util.Locale;
import java.util.Set;

@Service
public class OwnerConnectorService {

    private static final Set<String> SUPPORTED_STATUSES = Set.of(
            "AVAILABLE",
            "OCCUPIED",
            "MAINTENANCE",
            "INACTIVE",
            "OUT_OF_SERVICE"
    );

    private final ConnectorRepository connectorRepository;
    private final ChargerRepository chargerRepository;
    private final ChargingStationRepository chargingStationRepository;
    private final UserRepository userRepository;
    private final BookingRepository bookingRepository;

    public OwnerConnectorService(
            ConnectorRepository connectorRepository,
            ChargerRepository chargerRepository,
            ChargingStationRepository chargingStationRepository,
            UserRepository userRepository,
            BookingRepository bookingRepository) {

        this.connectorRepository = connectorRepository;
        this.chargerRepository = chargerRepository;
        this.chargingStationRepository = chargingStationRepository;
        this.userRepository = userRepository;
        this.bookingRepository = bookingRepository;
    }

    @Transactional(readOnly = true)
    public List<OwnerConnectorResponse> getOwnerConnectors(String email) {
        ChargingStation station = getOwnerStation(email);

        return connectorRepository
                .findAllByChargerChargingStationId(station.getId())
                .stream()
                .map(this::convertToResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public OwnerConnectorResponse getOwnerConnectorById(
            String email, Long connectorId) {

        ChargingStation station = getOwnerStation(email);
        Connector connector = getOwnedConnectorForUpdate(connectorId, station);

        return convertToResponse(connector);
    }

        // Create a connector within the owner's assigned station
        @Transactional(isolation = Isolation.READ_COMMITTED)
        public OwnerConnectorResponse createConnector(
                String email, ConnectorRequest request) {

        ChargingStation station = getOwnerStation(email);

        Integer connectorNumber = validateConnectorNumber(
                request.getConnectorNumber()
        );

        String normalizedStatus = validateAndNormalizeStatus(
                request.getStatus()
        );

        // Lock the charger and verify station ownership
        Charger charger = getOwnedChargerForUpdate(
                request.getChargerId(), station
        );

        // Prevent duplicate connector numbers within the same charger
        if (connectorRepository.existsByChargerIdAndConnectorNumber(
                charger.getId(), connectorNumber)) {

                throw new ResponseStatusException(
                        HttpStatus.CONFLICT,
                        "Connector number already exists for this charger"
                );
        }

        validateChargerCapacity(charger);

        Connector connector = new Connector();
        connector.setConnectorNumber(connectorNumber);
        connector.setStatus(normalizedStatus);
        connector.setCharger(charger);

        Connector savedConnector = connectorRepository.save(connector);

        return convertToResponse(savedConnector);
        }
        // Update a connector after verifying station ownership
        @Transactional(isolation = Isolation.READ_COMMITTED)
        public OwnerConnectorResponse updateConnector(
                String email, Long connectorId, ConnectorRequest request) {

        ChargingStation station = getOwnerStation(email);
        Connector connector = getOwnedConnector(connectorId, station);

        Integer connectorNumber = validateConnectorNumber(
                request.getConnectorNumber()
        );

        String normalizedStatus = validateAndNormalizeStatus(
                request.getStatus()
        );

        Charger charger = getOwnedChargerForUpdate(
                request.getChargerId(), station
        );

        Long currentChargerId = connector.getCharger().getId();

        boolean isChangingCharger =
                !currentChargerId.equals(charger.getId());

        // Prevent connector reassignment when booking records exist
        if (isChangingCharger
                && bookingRepository.existsByConnectorId(connectorId)) {

                throw new ResponseStatusException(
                        HttpStatus.CONFLICT,
                        "Cannot move connector to another charger because booking records exist"
                );
        }

        // Prevent duplicate connector numbers, excluding the current connector
        if (connectorRepository
                .existsByChargerIdAndConnectorNumberAndIdNot(
                        charger.getId(), connectorNumber, connectorId)) {

                throw new ResponseStatusException(
                        HttpStatus.CONFLICT,
                        "Connector number already exists for this charger"
                );
        }

        // Validate destination capacity only when changing the charger
        if (isChangingCharger) {
                validateChargerCapacity(charger);
        }

        connector.setConnectorNumber(connectorNumber);
        connector.setStatus(normalizedStatus);
        connector.setCharger(charger);

        Connector updatedConnector = connectorRepository.save(connector);

        return convertToResponse(updatedConnector);
        }


        @Transactional(isolation = Isolation.READ_COMMITTED)
        public void deleteConnector(String email, Long connectorId) {

        ChargingStation station = getOwnerStation(email);
        Connector connector = getOwnedConnector(connectorId, station);

        if (bookingRepository.existsByConnectorId(connectorId)) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Cannot delete connector because booking records exist");
        }

        connectorRepository.delete(connector);
    }

    private ChargingStation getOwnerStation(String email) {

        User owner = userRepository.findByEmail(email)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Owner account not found"));

        if (owner.getRole() != Role.OWNER) {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "Only owners can manage connectors");
        }

        return chargingStationRepository.findByOwner_Id(owner.getId())
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "No charging station assigned to this owner"));
    }

        // Validate available connector capacity
        private void validateChargerCapacity(Charger charger) {

        Integer declaredCapacity = charger.getNoOfConnector();

        if (declaredCapacity == null || declaredCapacity <= 0) {

                throw new ResponseStatusException(
                        HttpStatus.CONFLICT,
                        "Charger does not have a valid connector capacity"
                );
        }

        long actualConnectorCount =
                connectorRepository.countByChargerId(charger.getId());

        // Prevent adding connectors beyond the declared capacity
        if (actualConnectorCount >= declaredCapacity) {

                throw new ResponseStatusException(
                        HttpStatus.CONFLICT,
                        "Charger connector capacity is full. Maximum allowed: "
                                + declaredCapacity
                );
        }
        }

    private Integer validateConnectorNumber(Integer connectorNumber) {
        if (connectorNumber == null || connectorNumber <= 0) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Connector number must be greater than zero");
        }
        return connectorNumber;
    }

    private String validateAndNormalizeStatus(String status) {
        if (status == null || status.trim().isEmpty()) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Connector status is required");
        }
        String normalized = status.trim().toUpperCase(Locale.ROOT);
        if (!SUPPORTED_STATUSES.contains(normalized)) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Unsupported connector status: " + status.trim());
        }
        return normalized;
    }

    private Charger getOwnedChargerForUpdate(
            Long chargerId, ChargingStation station) {

        if (chargerId == null || chargerId <= 0) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST, "Valid charger ID is required");
        }

        Charger charger = chargerRepository.findByIdForUpdate(chargerId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Charger not found"));

        if (charger.getChargingStation() == null
                || !station.getId().equals(
                        charger.getChargingStation().getId())) {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "You are not allowed to access this charger");
        }

        return charger;
    }

    private Connector getOwnedConnector(
            Long connectorId, ChargingStation station) {

        Connector connector = connectorRepository.findById(connectorId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Connector not found"));

        Charger charger = connector.getCharger();

        if (charger == null
                || charger.getChargingStation() == null
                || !station.getId().equals(
                        charger.getChargingStation().getId())) {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "You are not allowed to access this connector");
        }

        return connector;
    }

        // Lock the connector before modification and verify station ownership
        private Connector getOwnedConnectorForUpdate(
                Long connectorId, ChargingStation station) {

        Connector connector = connectorRepository
                .findByIdForUpdate(connectorId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Connector not found"
                ));

        if (connector.getCharger() == null
                || connector.getCharger().getChargingStation() == null
                || !station.getId().equals(
                        connector.getCharger()
                                .getChargingStation().getId())) {

                throw new ResponseStatusException(
                        HttpStatus.FORBIDDEN,
                        "You are not allowed to access this connector"
                );
        }

        return connector;
        }

    private OwnerConnectorResponse convertToResponse(
            Connector connector) {

        OwnerConnectorResponse response = new OwnerConnectorResponse();
        response.setId(connector.getId());
        response.setConnectorNumber(connector.getConnectorNumber());
        response.setStatus(connector.getStatus());
        response.setChargerId(connector.getCharger().getId());

        return response;
    }
}
