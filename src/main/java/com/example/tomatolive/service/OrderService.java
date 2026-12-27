package com.example.tomatolive.service;

import com.example.tomatolive.dto.CreateOrderRequest;
import com.example.tomatolive.dto.OrderResponse;
import com.example.tomatolive.entity.*;
import com.example.tomatolive.exception.ApiException;
import com.example.tomatolive.repository.*;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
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
    private final RiderRepository riderRepository;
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
            RiderRepository riderRepository,
            TransactionTemplate transactionTemplate
    ) {
        this.orderRepository = orderRepository;
        this.orderItemRepository = orderItemRepository;
        this.orderEventRepository = orderEventRepository;
        this.idempotencyRepository = idempotencyRepository;
        this.appUserRepository = appUserRepository;
        this.riderRepository = riderRepository;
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
    @Transactional
    public OrderResponse changeStatus(
            UUID orderId,
            OrderStatus target,
            UUID callerId
    ) {

        AppUser caller = appUserRepository.findById(callerId)
                .orElseThrow(() -> ApiException.notFound("User"));

        FoodOrder order = orderRepository.findForUpdate(orderId)
                .orElseThrow(() -> ApiException.notFound("Order"));

        boolean allowed = switch (caller.getRole()) {
            case RESTAURANT ->
                    order.getRestaurantId().equals(callerId)
                            && (target == OrderStatus.ACCEPTED
                            || target == OrderStatus.READY
                            || target == OrderStatus.CANCELLED);

            case RIDER ->
                    order.getRiderId() != null
                            && order.getRiderId().equals(callerId)
                            && (target == OrderStatus.PICKED_UP
                            || target == OrderStatus.DELIVERED);

            case CUSTOMER ->
                    order.getCustomerId().equals(callerId)
                            && target == OrderStatus.CANCELLED;

            case ADMIN -> true;
        };

        // 1. Verify caller permission first
        if (!allowed) {
            throw ApiException.forbidden(
                    "You are not allowed to change this order status"
            );
        }

        // 2. Repeated acceptance is harmless
        if (target == OrderStatus.ACCEPTED
                && order.getStatus() == OrderStatus.ACCEPTED) {
            return toResponse(order);
        }

        // 3. Payment must be completed before acceptance
        if (target == OrderStatus.ACCEPTED
                && order.getPaymentStatus() != PaymentStatus.PAID) {
            throw ApiException.conflict(
                    "PAYMENT_REQUIRED",
                    "Order cannot be accepted before payment"
            );
        }

        // 4. Customer cannot cancel after READY
        if (caller.getRole() == Role.CUSTOMER
                && order.getStatus() == OrderStatus.READY) {
            throw ApiException.conflict(
                    "CANCEL_NOT_ALLOWED",
                    "Customer cannot cancel an order once it is READY"
            );
        }

        // 5. Validate state transition
        if (!order.getStatus().canMoveTo(target)) {
            throw ApiException.conflict(
                    "ILLEGAL_TRANSITION",
                    "Cannot move order from " + order.getStatus()
                            + " to " + target
            );
        }

        // 6. Rider must be assigned before pickup
        if (target == OrderStatus.PICKED_UP
                && order.getRiderId() == null) {
            throw ApiException.conflict(
                    "NO_RIDER",
                    "Order cannot be picked up without an assigned rider"
            );
        }

        transition(order, target);

        return toResponse(order);
    }

    @Transactional
    public void processSuccessfulPayment(UUID orderId, BigDecimal amount) {

        FoodOrder order = orderRepository.findForUpdate(orderId)
                .orElseThrow(() -> ApiException.notFound("Order"));

        if (order.getTotal().compareTo(amount) != 0) {
            throw ApiException.unprocessable(
                    "AMOUNT_MISMATCH",
                    "Payment amount does not match order total"
            );
        }

        // Mark payment as paid.
        order.setPaymentStatus(PaymentStatus.PAID);
        orderRepository.save(order);

        // Record payment event in the order timeline.
        OrderEvent paidEvent = new OrderEvent();
        paidEvent.setOrderId(order.getId());
        paidEvent.setType("PAID");
        paidEvent.setAt(Instant.now());

        orderEventRepository.save(paidEvent);

        // A cancelled order must never become ACCEPTED.
        if (order.getStatus() == OrderStatus.CANCELLED) {
            return;
        }

        // Only PLACED orders automatically move to ACCEPTED.
        if (order.getStatus() == OrderStatus.PLACED) {
            transition(order, OrderStatus.ACCEPTED);
        }
    }


    private void transition(FoodOrder order, OrderStatus target) {

        order.setStatus(target);
        orderRepository.save(order);

        OrderEvent event = new OrderEvent();
        event.setOrderId(order.getId());
        event.setType(target.name());
        event.setAt(Instant.now());

        orderEventRepository.save(event);

        if (target == OrderStatus.DELIVERED
                || target == OrderStatus.CANCELLED) {

            if (order.getRiderId() != null) {
                riderRepository.releaseSlot(order.getRiderId());
            }
        }

        // TODO Part 6: Enqueue order for dispatch when status becomes READY.

        // TODO Part 7: Publish realtime order status event.
    }
    @Transactional(readOnly = true)
    public OrderResponse getOrder(UUID orderId, UUID callerId) {

        AppUser caller = appUserRepository.findById(callerId)
                .orElseThrow(() -> ApiException.notFound("User"));

        FoodOrder order = orderRepository.findById(orderId)
                .orElseThrow(() -> ApiException.notFound("Order"));

        boolean allowed = switch (caller.getRole()) {
            case CUSTOMER -> order.getCustomerId().equals(callerId);
            case RESTAURANT -> order.getRestaurantId().equals(callerId);
            case RIDER -> order.getRiderId() != null
                    && order.getRiderId().equals(callerId);
            case ADMIN -> true;
        };

        if (!allowed) {
            throw ApiException.forbidden(
                    "You are not allowed to view this order"
            );
        }

        return toResponse(order);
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