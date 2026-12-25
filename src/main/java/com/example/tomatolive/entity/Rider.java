package com.example.tomatolive.entity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.util.UUID;

@Entity
@Table(name = "riders")
public class Rider {

    @Id
    @Column(name = "id", columnDefinition = "uuid")
    private UUID id;


    private int capacity;

    private int activeLoad;

    public UUID getId() {
        return id;
    }

    public void setId(UUID id) {
        this.id = id;
    }

    public int getCapacity() {
        return capacity;
    }

    public void setCapacity(int capacity) {
        this.capacity = capacity;
    }

    public int getActiveLoad() {
        return activeLoad;
    }

    public void setActiveLoad(int activeLoad) {
        this.activeLoad = activeLoad;
    }
}
