package com.example.Ev_Station_Backend.dto.connector;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class ConnectorRequest {

    @NotNull(message = "Connector number is required")
    @Positive(message = "Connector number must be greater than zero")
    private Integer connectorNumber;

    @NotBlank(message = "Connector status is required")
    private String status;

    @NotNull(message = "Charger ID is required")
    @Positive(message = "Charger ID must be greater than zero")
    private Long chargerId;
}