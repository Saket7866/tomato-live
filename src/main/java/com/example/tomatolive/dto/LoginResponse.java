package com.example.tomatolive.dto;

import com.example.tomatolive.entity.Role;
import com.fasterxml.jackson.annotation.JsonProperty;

import java.util.UUID;

public record LoginResponse(
        String token,
        @JsonProperty("user_id") UUID userId,
        Role role
) {
}
