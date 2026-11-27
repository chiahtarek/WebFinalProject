package com.finalweb.demo.entity;

import jakarta.persistence.Embeddable;

@Embeddable
public record Coordinates(double latitude, double longitude) {
    public Coordinates {
        if (!Double.isFinite(latitude) || !Double.isFinite(longitude)
                || Math.abs(latitude) > 90 || Math.abs(longitude) > 180) {
            throw new IllegalArgumentException("Coordinates are outside the valid range");
        }
    }

    public double kilometersTo(Coordinates destination) {
        double lat1 = Math.toRadians(latitude);
        double lat2 = Math.toRadians(destination.latitude);
        double halfLat = Math.sin((lat2 - lat1) / 2);
        double halfLon = Math.sin(Math.toRadians(destination.longitude - longitude) / 2);
        double a = halfLat * halfLat + Math.cos(lat1) * Math.cos(lat2) * halfLon * halfLon;
        return 6371.0088 * 2 * Math.asin(Math.sqrt(Math.min(1, a)));
    }
}
