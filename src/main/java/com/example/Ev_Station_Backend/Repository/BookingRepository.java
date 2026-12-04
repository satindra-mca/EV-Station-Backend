package com.example.Ev_Station_Backend.Repository;

import com.example.Ev_Station_Backend.entity.Booking;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;
import java.util.List;

import java.util.Optional;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.Lock;

public interface BookingRepository extends JpaRepository<Booking, Long> {

    @Query("""
        SELECT COUNT(b) > 0
        FROM Booking b
        WHERE b.connector.id = :connectorId
          AND b.status <> com.example.Ev_Station_Backend.Enum.BookingStatus.CANCELLED
          AND :startTime < b.endTime
          AND :endTime > b.startTime
    """)
    boolean existsOverlappingBooking(
            @Param("connectorId") Long connectorId,
            @Param("startTime") LocalDateTime startTime,
            @Param("endTime") LocalDateTime endTime
    );

    List<Booking> findAllByUserIdOrderByCreatedAtDesc(Long userId);
    boolean existsByUserId(Long userId);
    boolean existsByConnectorChargerId(Long chargerId);
    boolean existsByConnectorChargerChargingStationId(Long stationId);
    boolean existsByConnectorId(Long connectorId);

    long countByStartTimeGreaterThanEqualAndStartTimeLessThan(
            LocalDateTime startTime,
            LocalDateTime endTime
    );

    List<Booking> findAllByConnector_Charger_ChargingStation_IdAndStartTimeGreaterThanEqualAndStartTimeLessThanOrderByStartTimeAsc(
        Long stationId,
        LocalDateTime startTime,
        LocalDateTime endTime
    );

    List<Booking> findAllByConnector_Charger_ChargingStation_IdOrderByStartTimeAsc(
        Long stationId
    );

    List<Booking> findAllByConnector_Id(Long connectorId);

    /**
     * Retrieves the connector ID without loading a managed
     * Booking entity before acquiring the connector lock.
     */
    @Query("""
        SELECT b.connector.id
        FROM Booking b
        WHERE b.id = :bookingId
    """)
    Optional<Long> findConnectorIdByBookingId(
            @Param("bookingId") Long bookingId
    );

    /**
     * Retrieves and locks a booking for a state transition.
     * The connector lock must be acquired first.
     */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
        SELECT b
        FROM Booking b
        WHERE b.id = :bookingId
    """)
    Optional<Booking> findByIdForUpdate(
            @Param("bookingId") Long bookingId
    );
}