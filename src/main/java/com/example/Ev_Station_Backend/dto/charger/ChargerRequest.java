package com.example.Ev_Station_Backend.dto.charger;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

public class ChargerRequest {

    @NotBlank(message = "Charger type is required")
    private String chargerType;

    @NotBlank(message = "Charger rating is required")
    private String chargerRating;

    @NotBlank(message = "Connector rating is required")
    private String connectorRating;

    @NotNull(message = "Number of connectors is required")
    @Positive(message = "Number of connectors must be greater than zero")
    private Integer noOfConnector;

    private Long chargingStationId;

    // Getters and Setters

    public String getChargerType() {
        return chargerType;
    }

    public void setChargerType(String chargerType) {
        this.chargerType = chargerType;
    }

    public String getChargerRating() {
        return chargerRating;
    }

    public void setChargerRating(String chargerRating) {
        this.chargerRating = chargerRating;
    }

    public String getConnectorRating() {
        return connectorRating;
    }

    public void setConnectorRating(String connectorRating) {
        this.connectorRating = connectorRating;
    }

    public Integer getNoOfConnector() {
        return noOfConnector;
    }

    public void setNoOfConnector(Integer noOfConnector) {
        this.noOfConnector = noOfConnector;
    }

    public Long getChargingStationId() {
        return chargingStationId;
    }

    public void setChargingStationId(Long chargingStationId) {
        this.chargingStationId = chargingStationId;
    }
}