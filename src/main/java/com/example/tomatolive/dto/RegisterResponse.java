package com.example.tomatolive.dto;

import com.example.tomatolive.entity.Role;
import com.fasterxml.jackson.annotation.JsonProperty;

import java.util.UUID;

public record RegisterResponse(
        @JsonProperty("user_id") UUID userId,
        Role role
) {
}