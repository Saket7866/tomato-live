package com.example.tomatolive.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

public record CreateOrderRequest(

        @NotNull
        @JsonProperty("restaurant_id")
        UUID restaurantId,

        @NotEmpty
        @Valid
        List<ItemRequest> items,

        @JsonProperty("drop_lat")
        Double dropLat,

        @JsonProperty("drop_lng")
        Double dropLng

) {
    public record ItemRequest(

            @NotBlank
            String name,

            @Min(1)
            int qty,

            @NotNull
            @DecimalMin("0.00")
            BigDecimal price

    ) {}
}
