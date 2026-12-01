package com.example.Ev_Station_Backend.Service.owner;

import com.example.Ev_Station_Backend.Enum.Role;
import com.example.Ev_Station_Backend.Repository.BookingRepository;
import com.example.Ev_Station_Backend.Repository.ChargerRepository;
import com.example.Ev_Station_Backend.Repository.ChargingStationRepository;
import com.example.Ev_Station_Backend.Repository.UserRepository;
import com.example.Ev_Station_Backend.dto.charger.ChargerRequest;
import com.example.Ev_Station_Backend.dto.charger.ChargerResponse;
import com.example.Ev_Station_Backend.entity.Charger;
import com.example.Ev_Station_Backend.entity.ChargingStation;
import com.example.Ev_Station_Backend.entity.User;
import com.example.Ev_Station_Backend.Service.charger.ChargerPricingService;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import com.example.Ev_Station_Backend.Repository.ConnectorRepository;
import org.springframework.transaction.annotation.Isolation;

import java.util.List;

@Service
public class OwnerChargerService {

    private final ChargerRepository chargerRepository;
    private final ChargingStationRepository chargingStationRepository;
    private final UserRepository userRepository;
    private final BookingRepository bookingRepository;
    private final ChargerPricingService chargerPricingService;
    private final ConnectorRepository connectorRepository;

        public OwnerChargerService(
                ChargerRepository chargerRepository,
                ChargingStationRepository chargingStationRepository,
                UserRepository userRepository,
                BookingRepository bookingRepository,
                ChargerPricingService chargerPricingService,
                ConnectorRepository connectorRepository) {

        this.chargerRepository = chargerRepository;
        this.chargingStationRepository = chargingStationRepository;
        this.userRepository = userRepository;
        this.bookingRepository = bookingRepository;
        this.chargerPricingService = chargerPricingService;
        this.connectorRepository = connectorRepository;
        }

    // Get all chargers belonging to the logged-in owner's station
    @Transactional(readOnly = true)
    public List<ChargerResponse> getOwnerChargers(String email) {

        ChargingStation station = getOwnerStation(email);

        return chargerRepository
                .findAllByChargingStationId(station.getId())
                .stream()
                .map(this::convertToResponse)
                .toList();
    }

    // Get one charger after verifying station ownership
    @Transactional(readOnly = true)
    public ChargerResponse getOwnerChargerById(
            String email, Long chargerId) {

        ChargingStation station = getOwnerStation(email);
        Charger charger = getOwnedCharger(chargerId, station);

        return convertToResponse(charger);
    }

    // Create a charger in the owner's assigned station
    @Transactional
    public ChargerResponse createCharger(
            String email, ChargerRequest request) {

        ChargingStation station = getOwnerStation(email);

        Charger charger = new Charger();
        applyChargerFields(charger, request);

        // Never trust a station ID supplied by the client
        charger.setChargingStation(station);

        Charger savedCharger = chargerRepository.save(charger);

        return convertToResponse(savedCharger);
    }

        // Update a charger only if it belongs to the owner's station
        // Use the latest committed connector count during capacity validation
        @Transactional(isolation = Isolation.READ_COMMITTED)
        public ChargerResponse updateCharger(
                String email,
                Long chargerId,
                ChargerRequest request) {

        ChargingStation station = getOwnerStation(email);

        Charger charger = getOwnedChargerForUpdate(
                chargerId, station
        );

        applyChargerFields(charger, request);

        long actualConnectorCount =
                connectorRepository.countByChargerId(chargerId);

        if (request.getNoOfConnector() < actualConnectorCount) {
                throw new ResponseStatusException(
                        HttpStatus.CONFLICT,
                        "Charger capacity cannot be less than existing connector count: "
                                + actualConnectorCount
                );
        }

        Charger updatedCharger = chargerRepository.save(charger);

        return convertToResponse(updatedCharger);
        }

    private void applyChargerFields(
            Charger charger,
            ChargerRequest request) {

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

    // Delete only when no booking references this charger's connectors
    @Transactional
    public void deleteCharger(String email, Long chargerId) {

        ChargingStation station = getOwnerStation(email);
        Charger charger = getOwnedCharger(chargerId, station);

        if (bookingRepository.existsByConnectorChargerId(chargerId)) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Cannot delete charger because booking records exist"
            );
        }

        chargerRepository.delete(charger);
    }

    // Verify the logged-in user is an owner with an assigned station
    private ChargingStation getOwnerStation(String email) {

        User owner = userRepository.findByEmail(email)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Owner account not found"
                ));

        if (owner.getRole() != Role.OWNER) {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "Only owners can manage chargers"
            );
        }

        return chargingStationRepository.findByOwner_Id(owner.getId())
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "No charging station assigned to this owner"
                ));
    }

    // Prevent access to chargers belonging to another station
    private Charger getOwnedCharger(
            Long chargerId, ChargingStation station) {

        Charger charger = chargerRepository.findById(chargerId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Charger not found"
                ));

        if (charger.getChargingStation() == null
                || !station.getId().equals(
                        charger.getChargingStation().getId())) {

            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "You are not allowed to access this charger"
            );
        }

        return charger;
    }

        // Lock a charger for modification and verify station ownership
        private Charger getOwnedChargerForUpdate(
                Long chargerId, ChargingStation station) {

        Charger charger = chargerRepository
                .findByIdForUpdate(chargerId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Charger not found"
                ));

        if (charger.getChargingStation() == null
                || !station.getId().equals(
                        charger.getChargingStation().getId())) {

                throw new ResponseStatusException(
                        HttpStatus.FORBIDDEN,
                        "You are not allowed to access this charger"
                );
        }

        return charger;
        }

    // Convert entity to response DTO
    private ChargerResponse convertToResponse(Charger charger) {

        ChargerResponse response = new ChargerResponse();

        response.setId(charger.getId());
        response.setChargerType(charger.getChargerType());
        response.setChargerRating(charger.getChargerRating());
        response.setConnectorRating(charger.getConnectorRating());
        response.setNoOfConnector(charger.getNoOfConnector());
        response.setChargingStationId(
                charger.getChargingStation().getId()
        );
        response.setPricePerKwh(
        chargerPricingService.getPricePerKwh(
                charger.getChargerType()
        )
);

        return response;
    }
}