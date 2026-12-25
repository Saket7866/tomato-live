package com.example.tomatolive.dto;

import com.example.tomatolive.entity.OrderStatus;
import jakarta.validation.constraints.NotNull;

public record OrderStatusRequest(

        @NotNull
        OrderStatus status

) {}
