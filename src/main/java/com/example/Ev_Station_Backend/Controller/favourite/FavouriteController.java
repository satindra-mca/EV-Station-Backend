package com.example.Ev_Station_Backend.Controller.favourite;

import com.example.Ev_Station_Backend.Service.favourite.FavouriteService;
import com.example.Ev_Station_Backend.dto.station.ChargingStationResponse;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/favourites")
public class FavouriteController {

    private final FavouriteService favouriteService;

    public FavouriteController(FavouriteService favouriteService) {
        this.favouriteService = favouriteService;
    }

    @GetMapping
    public ResponseEntity<List<ChargingStationResponse>> getMyFavourites(Authentication authentication) {
        return ResponseEntity.ok(favouriteService.getMyFavourites(authentication.getName()));
    }

    @GetMapping("/ids")
    public ResponseEntity<List<Long>> getMyFavouriteIds(Authentication authentication) {
        return ResponseEntity.ok(favouriteService.getMyFavouriteStationIds(authentication.getName()));
    }

    @GetMapping("/{stationId}/status")
    public ResponseEntity<Map<String, Boolean>> getFavouriteStatus(
            @PathVariable Long stationId,
            Authentication authentication) {
        boolean favourite = favouriteService.isFavourite(authentication.getName(), stationId);
        return ResponseEntity.ok(Map.of("favourite", favourite));
    }

    @PostMapping("/{stationId}")
    public ResponseEntity<ChargingStationResponse> addFavourite(
            @PathVariable Long stationId,
            Authentication authentication) {
        return ResponseEntity.ok(favouriteService.addFavourite(authentication.getName(), stationId));
    }

    @DeleteMapping("/{stationId}")
    public ResponseEntity<Void> removeFavourite(
            @PathVariable Long stationId,
            Authentication authentication) {
        favouriteService.removeFavourite(authentication.getName(), stationId);
        return ResponseEntity.noContent().build();
    }
}
