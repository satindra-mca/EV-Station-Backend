package com.example.Ev_Station_Backend.Repository;
import com.example.Ev_Station_Backend.entity.Charger;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.util.Optional;
import java.util.List;

public interface ChargerRepository
        extends JpaRepository<Charger, Long> {

    Optional<Charger> findByBeeSourceIndex(Long beeSourceIndex);
    List<Charger> findAllByChargingStationId(Long stationId);
    boolean existsByChargingStationId(Long stationId);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT c FROM Charger c WHERE c.id = :chargerId")
    Optional<Charger> findByIdForUpdate(@Param("chargerId") Long chargerId);

}