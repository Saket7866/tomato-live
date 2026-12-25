
package com.example.tomatolive.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.Instant;

@Entity
@Table(name = "payment_events")
public class PaymentEvent {

    @Id
    @Column(nullable = false, updatable = false)
    private String id;

    @Column(nullable = false)
    private String type;

    @Column(nullable = false, updatable = false)
    private Instant receivedAt;

    protected PaymentEvent() {
    }

    public PaymentEvent(String id, String type) {
        this.id = id;
        this.type = type;
        this.receivedAt = Instant.now();
    }

    public String getId() {
        return id;
    }

    public String getType() {
        return type;
    }

    public Instant getReceivedAt() {
        return receivedAt;
    }
}

