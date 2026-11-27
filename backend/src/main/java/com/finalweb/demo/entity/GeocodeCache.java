package com.finalweb.demo.entity;

import jakarta.persistence.*;
import java.time.Instant;

@Entity
@Table(name = "geocode_cache")
public class GeocodeCache {
    @Id
    private String lookupKey;
    @Embedded
    private Coordinates coordinates;
    private Instant createdAt;

    protected GeocodeCache() {}

    public GeocodeCache(String lookupKey, Coordinates coordinates) {
        this.lookupKey = lookupKey;
        this.coordinates = coordinates;
        this.createdAt = Instant.now();
    }

    public Coordinates coordinates() { return coordinates; }
}
