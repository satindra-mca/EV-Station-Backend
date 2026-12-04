package com.example.Ev_Station_Backend.dto.admin;

import com.example.Ev_Station_Backend.Enum.Role;

public record AdminOwnerResponse(
        Long id,
        String name,
        String email,
        String mobile,
        Role role,
        Long stationId,
        String stationName,
        String stationCity
) {
}
