package com.example.tomatolive.controller;

import com.example.tomatolive.dto.CreateOrderRequest;
import com.example.tomatolive.service.OrderService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import com.example.tomatolive.dto.OrderResponse;
import com.example.tomatolive.dto.OrderStatusRequest;
import jakarta.validation.Valid;

import java.util.UUID;

@RestController
@RequestMapping("/api/orders")
public class OrderController {

    private final OrderService orderService;

    public OrderController(OrderService orderService) {
        this.orderService = orderService;
    }

    @PostMapping
    @PreAuthorize("hasRole('CUSTOMER')")
    public ResponseEntity<?> createOrder(
            @RequestHeader("Idempotency-Key") String idempotencyKey,
            @Valid @RequestBody CreateOrderRequest request,
            Authentication authentication
    ) {
        UUID customerId = UUID.fromString(authentication.getName());

        OrderService.CreateOrderResult result = orderService.create(
                customerId,
                idempotencyKey,
                request
        );

        HttpStatus status = result.replayed()
                ? HttpStatus.OK
                : HttpStatus.CREATED;

        return ResponseEntity.status(status)
                .header("Idempotent-Replayed",
                        String.valueOf(result.replayed()))
                .body(result.order());
    }
    @PostMapping("/{id}/status")
    public ResponseEntity<OrderResponse> changeStatus(
            @PathVariable UUID id,
            @Valid @RequestBody OrderStatusRequest request,
            Authentication authentication
    ) {
        UUID callerId = UUID.fromString(authentication.getName());

        OrderResponse response = orderService.changeStatus(
                id,
                request.status(),
                callerId
        );

        return ResponseEntity.ok(response);
    }
    @GetMapping("/{id}")
    public ResponseEntity<OrderResponse> getOrder(
            @PathVariable UUID id,
            Authentication authentication
    ) {
        UUID callerId = UUID.fromString(authentication.getName());

        OrderResponse response = orderService.getOrder(id, callerId);

        return ResponseEntity.ok(response);
    }
}
