package com.example.Ev_Station_Backend.Service.favourite;

import com.example.Ev_Station_Backend.Repository.ChargingStationRepository;
import com.example.Ev_Station_Backend.Repository.FavouriteRepository;
import com.example.Ev_Station_Backend.Repository.UserRepository;
import com.example.Ev_Station_Backend.Service.station.ChargingStationService;
import com.example.Ev_Station_Backend.dto.station.ChargingStationResponse;
import com.example.Ev_Station_Backend.entity.ChargingStation;
import com.example.Ev_Station_Backend.entity.Favourite;
import com.example.Ev_Station_Backend.entity.User;
import com.example.Ev_Station_Backend.exception.ResourceNotFoundException;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class FavouriteService {

    private final FavouriteRepository favouriteRepository;
    private final UserRepository userRepository;
    private final ChargingStationRepository chargingStationRepository;

    public FavouriteService(
            FavouriteRepository favouriteRepository,
            UserRepository userRepository,
            ChargingStationRepository chargingStationRepository) {
        this.favouriteRepository = favouriteRepository;
        this.userRepository = userRepository;
        this.chargingStationRepository = chargingStationRepository;
    }

    @Transactional(readOnly = true)
    public List<ChargingStationResponse> getMyFavourites(String userEmail) {
        User user = getAuthenticatedUser(userEmail);
        return favouriteRepository.findAllWithStationByUserIdOrderByCreatedAtDesc(user.getId())
                .stream()
                .map(favourite -> ChargingStationService.toResponse(favourite.getStation()))
                .toList();
    }

    @Transactional(readOnly = true)
    public List<Long> getMyFavouriteStationIds(String userEmail) {
        User user = getAuthenticatedUser(userEmail);
        return favouriteRepository.findStationIdsByUserId(user.getId());
    }

    @Transactional(readOnly = true)
    public boolean isFavourite(String userEmail, Long stationId) {
        User user = getAuthenticatedUser(userEmail);
        return favouriteRepository.existsByUserIdAndStationId(user.getId(), stationId);
    }

    @Transactional
    public ChargingStationResponse addFavourite(String userEmail, Long stationId) {
        User user = getAuthenticatedUser(userEmail);
        ChargingStation station = chargingStationRepository.findById(stationId)
                .orElseThrow(() -> new ResourceNotFoundException("Charging station not found with id: " + stationId));

        if (!favouriteRepository.existsByUserIdAndStationId(user.getId(), stationId)) {
            try {
                favouriteRepository.save(new Favourite(user, station));
            } catch (DataIntegrityViolationException ignored) {
                // Concurrent duplicate insert for the same user and station is safe to treat as already saved.
            }
        }
        return ChargingStationService.toResponse(station);
    }

    @Transactional
    public void removeFavourite(String userEmail, Long stationId) {
        User user = getAuthenticatedUser(userEmail);
        favouriteRepository.deleteByUserIdAndStationId(user.getId(), stationId);
    }

    private User getAuthenticatedUser(String userEmail) {
        return userRepository.findByEmail(userEmail)
                .orElseThrow(() -> new ResourceNotFoundException("User account not found"));
    }
}
