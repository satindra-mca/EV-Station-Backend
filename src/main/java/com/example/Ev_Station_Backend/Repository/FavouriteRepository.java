package com.example.Ev_Station_Backend.Repository;

import com.example.Ev_Station_Backend.entity.Favourite;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface FavouriteRepository extends JpaRepository<Favourite, Long> {

    @Query("SELECT f FROM Favourite f JOIN FETCH f.station s LEFT JOIN FETCH s.owner WHERE f.user.id = :userId ORDER BY f.createdAt DESC")
    List<Favourite> findAllWithStationByUserIdOrderByCreatedAtDesc(@Param("userId") Long userId);

    @Query("SELECT f.station.id FROM Favourite f WHERE f.user.id = :userId")
    List<Long> findStationIdsByUserId(@Param("userId") Long userId);

    boolean existsByUserIdAndStationId(Long userId, Long stationId);

    @Modifying
    @Query("DELETE FROM Favourite f WHERE f.user.id = :userId AND f.station.id = :stationId")
    void deleteByUserIdAndStationId(@Param("userId") Long userId, @Param("stationId") Long stationId);

    @Modifying
    @Query("DELETE FROM Favourite f WHERE f.user.id = :userId")
    void deleteByUserId(@Param("userId") Long userId);

    @Modifying
    @Query("DELETE FROM Favourite f WHERE f.station.id = :stationId")
    void deleteByStationId(@Param("stationId") Long stationId);
}
