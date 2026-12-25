package com.example.tomatolive.dto;

import com.example.tomatolive.entity.OrderStatus;
import com.example.tomatolive.entity.PaymentStatus;
import com.fasterxml.jackson.annotation.JsonProperty;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

public record OrderResponse(

        UUID id,

        OrderStatus status,

        BigDecimal total,

        @JsonProperty("payment_status")
        PaymentStatus paymentStatus,

        @JsonProperty("customer_id")
        UUID customerId,

        @JsonProperty("restaurant_id")
        UUID restaurantId,

        @JsonProperty("rider_id")
        UUID riderId,

        @JsonProperty("created_at")
        Instant createdAt

) {}

