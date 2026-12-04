package com.example.Ev_Station_Backend.Service.admin;

import com.example.Ev_Station_Backend.Enum.Role;
import com.example.Ev_Station_Backend.Repository.BookingRepository;
import com.example.Ev_Station_Backend.Repository.ChargerRepository;
import com.example.Ev_Station_Backend.Repository.ChargingStationRepository;
import com.example.Ev_Station_Backend.Repository.ConnectorRepository;
import com.example.Ev_Station_Backend.Repository.UserRepository;
import com.example.Ev_Station_Backend.dto.admin.AdminDashboardResponse;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;

@Service
public class AdminDashboardService {

    private final UserRepository userRepository;
    private final ChargingStationRepository chargingStationRepository;
    private final ChargerRepository chargerRepository;
    private final ConnectorRepository connectorRepository;
    private final BookingRepository bookingRepository;

    public AdminDashboardService(
            UserRepository userRepository,
            ChargingStationRepository chargingStationRepository,
            ChargerRepository chargerRepository,
            ConnectorRepository connectorRepository,
            BookingRepository bookingRepository) {
        this.userRepository = userRepository;
        this.chargingStationRepository = chargingStationRepository;
        this.chargerRepository = chargerRepository;
        this.connectorRepository = connectorRepository;
        this.bookingRepository = bookingRepository;
    }

    @Transactional(readOnly = true)
    public AdminDashboardResponse getDashboardStats() {

        LocalDate today = LocalDate.now();
        LocalDateTime startOfDay = today.atStartOfDay();
        LocalDateTime startOfNextDay = today.plusDays(1).atStartOfDay();

        return new AdminDashboardResponse(
                userRepository.count(),
                userRepository.countByRole(Role.USER),
                userRepository.countByRole(Role.OWNER),
                userRepository.countByRole(Role.ADMIN),
                chargingStationRepository.count(),
                chargingStationRepository.countByOwnerIsNotNull(),
                chargerRepository.count(),
                connectorRepository.count(),
                bookingRepository.count(),
                bookingRepository
                        .countByStartTimeGreaterThanEqualAndStartTimeLessThan(
                                startOfDay,
                                startOfNextDay
                        )
        );
    }
}
