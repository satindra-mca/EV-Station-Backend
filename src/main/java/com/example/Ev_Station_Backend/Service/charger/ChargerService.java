package com.example.Ev_Station_Backend.Service.charger;

import com.example.Ev_Station_Backend.Repository.BookingRepository;
import com.example.Ev_Station_Backend.Repository.ChargerRepository;
import com.example.Ev_Station_Backend.Repository.ChargingStationRepository;
import com.example.Ev_Station_Backend.Repository.ConnectorRepository;
import com.example.Ev_Station_Backend.dto.charger.ChargerRequest;
import com.example.Ev_Station_Backend.entity.Charger;
import com.example.Ev_Station_Backend.entity.ChargingStation;
import com.example.Ev_Station_Backend.exception.ResourceNotFoundException;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

@Service
public class ChargerService {

    private final ChargerRepository chargerRepository;
    private final ChargingStationRepository chargingStationRepository;
    private final ConnectorRepository connectorRepository;
    private final BookingRepository bookingRepository;
    private final ChargerPricingService chargerPricingService;

    public ChargerService(
            ChargerRepository chargerRepository,
            ChargingStationRepository chargingStationRepository,
            ConnectorRepository connectorRepository,
            BookingRepository bookingRepository,
            ChargerPricingService chargerPricingService) {

        this.chargerRepository = chargerRepository;
        this.chargingStationRepository = chargingStationRepository;
        this.connectorRepository = connectorRepository;
        this.bookingRepository = bookingRepository;
        this.chargerPricingService = chargerPricingService;
    }

    @Transactional
    public Charger saveCharger(Charger charger) {

        charger.setPricePerKwh(
                chargerPricingService.getPricePerKwh(
                        charger.getChargerType()
                )
        );

        return chargerRepository.save(charger);
    }

    @Transactional
    public Charger createCharger(ChargerRequest request) {
        if (request.getChargingStationId() == null
                || request.getChargingStationId() <= 0) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Valid charging station ID is required"
            );
        }

        ChargingStation station = chargingStationRepository
                .findById(request.getChargingStationId())
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Charging station not found with ID: "
                                + request.getChargingStationId()
                ));

        Charger charger = new Charger();
        applyChargerFields(charger, request);
        charger.setChargingStation(station);
        return chargerRepository.save(charger);
    }

    @Transactional(isolation = Isolation.READ_COMMITTED)
    public Charger updateCharger(Long id, ChargerRequest request) {

        Charger charger = chargerRepository.findByIdForUpdate(id)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Charger not found with ID: " + id
                ));

        applyChargerFields(charger, request);

        if (request.getChargingStationId() != null
                && request.getChargingStationId() > 0
                && !request.getChargingStationId().equals(
                        charger.getChargingStation().getId())) {
            if (bookingRepository.existsByConnectorChargerId(id)) {
                throw new ResponseStatusException(
                        HttpStatus.CONFLICT,
                        "Cannot move charger to another station because booking records exist"
                );
            }
            ChargingStation targetStation = chargingStationRepository
                    .findById(request.getChargingStationId())
                    .orElseThrow(() -> new ResourceNotFoundException(
                            "Charging station not found with ID: "
                                    + request.getChargingStationId()
                    ));
            charger.setChargingStation(targetStation);
        }

        long actualConnectorCount = connectorRepository.countByChargerId(id);
        if (request.getNoOfConnector() < actualConnectorCount) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Charger capacity cannot be less than existing connector count: "
                            + actualConnectorCount
            );
        }

        return chargerRepository.save(charger);
    }

    private void applyChargerFields(Charger charger, ChargerRequest request) {
        String chargerType = request.getChargerType() == null
                ? ""
                : request.getChargerType().trim();
        String chargerRating = request.getChargerRating() == null
                ? ""
                : request.getChargerRating().trim();
        String connectorRating = request.getConnectorRating() == null
                ? ""
                : request.getConnectorRating().trim();

        if (chargerType.isEmpty()) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Charger type is required"
            );
        }
        if (chargerRating.isEmpty()) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Charger rating is required"
            );
        }
        if (connectorRating.isEmpty()) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Connector rating is required"
            );
        }
        if (request.getNoOfConnector() == null
                || request.getNoOfConnector() <= 0) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Number of connectors must be greater than zero"
            );
        }

        charger.setChargerType(chargerType);
        charger.setChargerRating(chargerRating);
        charger.setConnectorRating(connectorRating);
        charger.setNoOfConnector(request.getNoOfConnector());
        charger.setPricePerKwh(
                chargerPricingService.getPricePerKwh(chargerType)
        );
    }

    @Transactional(readOnly = true)
    public List<Charger> getAllChargers() {
        return chargerRepository.findAll();
    }

    @Transactional(readOnly = true)
    public List<Charger> getChargersByStationId(Long stationId) {
        return chargerRepository.findAllByChargingStationId(stationId);
    }

    @Transactional(readOnly = true)
    public Charger getChargerById(Long id) {
        return chargerRepository.findById(id)
                .orElseThrow(() ->
                        new ResourceNotFoundException(
                                "Charger not found with ID: " + id
                        )
                );
    }

    @Transactional(isolation = Isolation.READ_COMMITTED)
    public void deleteCharger(Long id) {
        Charger charger = chargerRepository.findByIdForUpdate(id)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Charger not found with ID: " + id
                ));

        if (bookingRepository.existsByConnectorChargerId(id)) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Cannot delete charger because booking records exist"
            );
        }

        chargerRepository.delete(charger);
    }
}