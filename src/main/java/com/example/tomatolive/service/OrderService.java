package com.example.tomatolive.service;

import com.example.tomatolive.dto.CreateOrderRequest;
import com.example.tomatolive.dto.OrderResponse;
import com.example.tomatolive.entity.*;
import com.example.tomatolive.exception.ApiException;
import com.example.tomatolive.repository.*;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionTemplate;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.Instant;
import java.util.HexFormat;
import java.util.UUID;

@Service
public class OrderService {

    private final OrderRepository orderRepository;
    private final OrderItemRepository orderItemRepository;
    private final OrderEventRepository orderEventRepository;
    private final IdempotencyRepository idempotencyRepository;
    private final AppUserRepository appUserRepository;
    private final TransactionTemplate transactionTemplate;

    public OrderService(
            OrderRepository orderRepository,
            OrderItemRepository orderItemRepository,
            OrderEventRepository orderEventRepository,
            IdempotencyRepository idempotencyRepository,
            AppUserRepository appUserRepository,
            TransactionTemplate transactionTemplate
    ) {
        this.orderRepository = orderRepository;
        this.orderItemRepository = orderItemRepository;
        this.orderEventRepository = orderEventRepository;
        this.idempotencyRepository = idempotencyRepository;
        this.appUserRepository = appUserRepository;
        this.transactionTemplate = transactionTemplate;
    }

    public CreateOrderResult create(
            UUID customerId,
            String idempotencyKey,
            CreateOrderRequest request
    ) {
        if (idempotencyKey == null || idempotencyKey.isBlank()
                || idempotencyKey.length() > 200) {
            throw ApiException.badRequest(
                    "INVALID_IDEMPOTENCY_KEY",
                    "Idempotency-Key is required and must be at most 200 characters"
            );
        }

        AppUser customer = appUserRepository.findById(customerId)
                .orElseThrow(() -> ApiException.notFound("Customer"));

        if (customer.getRole() != Role.CUSTOMER) {
            throw ApiException.forbidden("Only customers can create orders");
        }

        AppUser restaurant = appUserRepository.findById(request.restaurantId())
                .orElseThrow(() -> ApiException.notFound("Restaurant"));

        if (restaurant.getRole() != Role.RESTAURANT) {
            throw ApiException.notFound("Restaurant");
        }

        Double dropLat = request.dropLat();
        Double dropLng = request.dropLng();

        if (dropLat == null && dropLng == null) {
            dropLat = customer.getLat();
            dropLng = customer.getLng();
        } else if (dropLat == null || dropLng == null) {
            throw ApiException.unprocessable(
                    "LOCATION_REQUIRED",
                    "Both drop_lat and drop_lng must be provided together"
            );
        }

        if (dropLat == null || dropLng == null) {
            throw ApiException.unprocessable(
                    "LOCATION_REQUIRED",
                    "Customer delivery location is not available"
            );
        }

        final double finalDropLat = dropLat;
        final double finalDropLng = dropLng;

        String requestHash = createRequestHash(
                request, finalDropLat, finalDropLng
        );

        try {
            return transactionTemplate.execute(status -> {

                var existing = idempotencyRepository
                        .findByCustomerIdAndIdemKey(customerId, idempotencyKey);

                if (existing.isPresent()) {
                    IdempotencyRecord record = existing.get();

                    if (!record.getRequestHash().equals(requestHash)) {
                        throw ApiException.unprocessable(
                                "IDEMPOTENCY_KEY_REUSED",
                                "This Idempotency-Key was already used with a different request"
                        );
                    }

                    FoodOrder original = orderRepository.findById(record.getOrderId())
                            .orElseThrow(() -> ApiException.notFound("Order"));

                    return new CreateOrderResult(toResponse(original), true);
                }

                IdempotencyRecord record = new IdempotencyRecord();
                record.setCustomerId(customerId);
                record.setIdemKey(idempotencyKey);
                record.setRequestHash(requestHash);

                idempotencyRepository.saveAndFlush(record);

                BigDecimal total = request.items().stream()
                        .map(item -> item.price()
                                .multiply(BigDecimal.valueOf(item.qty())))
                        .reduce(BigDecimal.ZERO, BigDecimal::add)
                        .setScale(2, RoundingMode.HALF_UP);

                FoodOrder order = new FoodOrder();
                order.setId(UUID.randomUUID());
                order.setCustomerId(customerId);
                order.setRestaurantId(restaurant.getId());
                order.setStatus(OrderStatus.PLACED);
                order.setPaymentStatus(PaymentStatus.UNPAID);
                order.setTotal(total);
                order.setPickupLat(restaurant.getLat());
                order.setPickupLng(restaurant.getLng());
                order.setDropLat(finalDropLat);
                order.setDropLng(finalDropLng);
                order.setCreatedAt(Instant.now());

                orderRepository.save(order);

                for (CreateOrderRequest.ItemRequest item : request.items()) {
                    OrderItem orderItem = new OrderItem();
                    orderItem.setOrderId(order.getId());
                    orderItem.setName(item.name());
                    orderItem.setQty(item.qty());
                    orderItem.setPrice(item.price());

                    orderItemRepository.save(orderItem);
                }

                OrderEvent event = new OrderEvent();
                event.setOrderId(order.getId());
                event.setType("PLACED");
                event.setAt(Instant.now());

                orderEventRepository.save(event);

                record.setOrderId(order.getId());
                idempotencyRepository.save(record);

                return new CreateOrderResult(toResponse(order), false);
            });

        } catch (DataIntegrityViolationException ex) {

            IdempotencyRecord winner = idempotencyRepository
                    .findByCustomerIdAndIdemKey(customerId, idempotencyKey)
                    .orElseThrow(() -> ex);

            if (!winner.getRequestHash().equals(requestHash)) {
                throw ApiException.unprocessable(
                        "IDEMPOTENCY_KEY_REUSED",
                        "This Idempotency-Key was already used with a different request"
                );
            }

            FoodOrder original = orderRepository.findById(winner.getOrderId())
                    .orElseThrow(() -> ApiException.notFound("Order"));

            return new CreateOrderResult(toResponse(original), true);
        }
    }

    private String createRequestHash(
            CreateOrderRequest request,
            double dropLat,
            double dropLng
    ) {
        StringBuilder canonical = new StringBuilder();

        canonical.append(request.restaurantId())
                .append("|")
                .append(dropLat)
                .append("|")
                .append(dropLng)
                .append("|");

        for (CreateOrderRequest.ItemRequest item : request.items()) {
            canonical.append(item.name())
                    .append(":")
                    .append(item.qty())
                    .append(":")
                    .append(item.price().toPlainString())
                    .append(";");
        }

        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] hash = digest.digest(
                    canonical.toString().getBytes(StandardCharsets.UTF_8)
            );
            return HexFormat.of().formatHex(hash);

        } catch (NoSuchAlgorithmException ex) {
            throw new IllegalStateException("SHA-256 is not available", ex);
        }
    }

    private OrderResponse toResponse(FoodOrder order) {
        return new OrderResponse(
                order.getId(),
                order.getStatus(),
                order.getTotal(),
                order.getPaymentStatus(),
                order.getCustomerId(),
                order.getRestaurantId(),
                order.getRiderId(),
                order.getCreatedAt()
        );
    }

    public record CreateOrderResult(
            OrderResponse order,
            boolean replayed
    ) {}
}