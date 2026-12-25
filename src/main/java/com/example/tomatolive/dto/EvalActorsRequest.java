package com.example.tomatolive.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Max;

public record EvalActorsRequest(

        @Min(0)
        @Max(1000)
        int riders,

        @Min(0)
        @Max(1000)
        int restaurants,

        @Min(0)
        @Max(1000)
        int customers,

        @NotNull
        @Valid
        Near near,

        @JsonProperty("rider_capacity")
        @Min(1)
        int riderCapacity

) {
    public record Near(
            double lat,
            double lng
    ) {}
}
