package com.example.tomatolive.order.entity;

public enum OrderStatus {
    PLACED,
    ACCEPTED,
    READY,
    PICKED_UP,
    DELIVERED,
    CANCELLED;

    public boolean canTransitionTo(OrderStatus nextStatus) {

        return switch (this) {

            case PLACED ->
                    nextStatus == ACCEPTED ||
                            nextStatus == CANCELLED;

            case ACCEPTED ->
                    nextStatus == READY ||
                            nextStatus == CANCELLED;

            case READY ->
                    nextStatus == PICKED_UP ||
                            nextStatus == CANCELLED;

            case PICKED_UP ->
                    nextStatus == DELIVERED;

            case DELIVERED, CANCELLED -> false;
        };
    }
}
