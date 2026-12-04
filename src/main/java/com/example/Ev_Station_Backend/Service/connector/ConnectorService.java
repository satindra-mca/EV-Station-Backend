package com.example.Ev_Station_Backend.Service.connector;

import com.example.Ev_Station_Backend.Repository.BookingRepository;
import com.example.Ev_Station_Backend.Repository.ChargerRepository;
import com.example.Ev_Station_Backend.Repository.ConnectorRepository;
import com.example.Ev_Station_Backend.dto.connector.ConnectorRequest;
import com.example.Ev_Station_Backend.entity.Charger;
import com.example.Ev_Station_Backend.entity.Connector;
import com.example.Ev_Station_Backend.exception.ResourceNotFoundException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.Locale;
import java.util.Set;

@Service
public class ConnectorService {

    private static final Set<String> SUPPORTED_STATUSES = Set.of(
            "AVAILABLE",
            "OCCUPIED",
            "MAINTENANCE",
            "INACTIVE",
            "OUT_OF_SERVICE"
    );

    private final ConnectorRepository connectorRepository;
    private final ChargerRepository chargerRepository;
    private final BookingRepository bookingRepository;

    public ConnectorService(
            ConnectorRepository connectorRepository,
            ChargerRepository chargerRepository,
            BookingRepository bookingRepository) {
        this.connectorRepository = connectorRepository;
        this.chargerRepository = chargerRepository;
        this.bookingRepository = bookingRepository;
    }

    @Transactional
    public Connector saveConnector(Connector connector) {
        return connectorRepository.save(connector);
    }

    @Transactional(isolation = Isolation.READ_COMMITTED)
    public Connector createConnector(ConnectorRequest request) {
        Integer connectorNumber = validateConnectorNumber(
                request.getConnectorNumber()
        );
        String normalizedStatus = validateAndNormalizeStatus(
                request.getStatus()
        );

        Charger charger = lockCharger(request.getChargerId());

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

        return connectorRepository.save(connector);
    }

    @Transactional(isolation = Isolation.READ_COMMITTED)
    public Connector updateConnector(Long id, ConnectorRequest request) {
        Connector connector = connectorRepository.findByIdForUpdate(id)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Connector not found with ID: " + id
                ));

        Integer connectorNumber = validateConnectorNumber(
                request.getConnectorNumber()
        );
        String normalizedStatus = validateAndNormalizeStatus(
                request.getStatus()
        );
        Charger charger = lockCharger(request.getChargerId());

        Long currentChargerId = connector.getCharger().getId();
        boolean isChangingCharger = !currentChargerId.equals(charger.getId());

        if (isChangingCharger && bookingRepository.existsByConnectorId(id)) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Cannot move connector to another charger because booking records exist"
            );
        }

        if (connectorRepository.existsByChargerIdAndConnectorNumberAndIdNot(
                charger.getId(), connectorNumber, id)) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Connector number already exists for this charger"
            );
        }

        if (isChangingCharger) {
            validateChargerCapacity(charger);
        }

        connector.setConnectorNumber(connectorNumber);
        connector.setStatus(normalizedStatus);
        connector.setCharger(charger);

        return connectorRepository.save(connector);
    }

    @Transactional(readOnly = true)
    public List<Connector> getAllConnectors() {
        return connectorRepository.findAll();
    }

    @Transactional(readOnly = true)
    public List<Connector> getConnectorsByChargerId(Long chargerId) {
        return connectorRepository.findAllByChargerId(chargerId);
    }

    @Transactional(readOnly = true)
    public Connector getConnectorById(Long id) {
        return connectorRepository.findById(id)
                .orElseThrow(() ->
                        new ResourceNotFoundException(
                                "Connector not found with ID: " + id
                        ));
    }

    @Transactional(isolation = Isolation.READ_COMMITTED)
    public void deleteConnector(Long id) {
        Connector connector = connectorRepository.findByIdForUpdate(id)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Connector not found with ID: " + id
                ));

        if (bookingRepository.existsByConnectorId(id)) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Cannot delete connector because booking records exist"
            );
        }

        connectorRepository.delete(connector);
    }

    private Charger lockCharger(Long chargerId) {
        if (chargerId == null || chargerId <= 0) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Valid charger ID is required"
            );
        }
        return chargerRepository.findByIdForUpdate(chargerId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Charger not found with ID: " + chargerId
                ));
    }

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
                    "Connector number must be greater than zero"
            );
        }
        return connectorNumber;
    }

    private String validateAndNormalizeStatus(String status) {
        if (status == null || status.trim().isEmpty()) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Connector status is required"
            );
        }
        String normalized = status.trim().toUpperCase(Locale.ROOT);
        if (!SUPPORTED_STATUSES.contains(normalized)) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Unsupported connector status: " + status.trim()
            );
        }
        return normalized;
    }
}