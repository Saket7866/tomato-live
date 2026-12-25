package com.example.tomatolive.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

public record EvalActorsRequest(

        @Min(0)
        @Max(1000)
        Integer riders,

        @Min(0)
        @Max(1000)
        Integer restaurants,

        @Min(0)
        @Max(1000)
        Integer customers,

        @NotNull
        @Valid
        Near near,

        @JsonProperty("rider_capacity")
        @Min(1)
        Integer riderCapacity
) {
        public record Near(double lat, double lng) {}
}