package com.example.Ev_Station_Backend.dto.owner;

import com.example.Ev_Station_Backend.entity.ChargerPricing;

import java.math.BigDecimal;

public record ChargerPricingResponse(
        Long id,
        String chargerType,
        BigDecimal pricePerKwh
) {
    public static ChargerPricingResponse from(ChargerPricing pricing) {
        return new ChargerPricingResponse(
                pricing.getId(),
                pricing.getChargerType(),
                pricing.getPricePerKwh()
        );
    }
}
