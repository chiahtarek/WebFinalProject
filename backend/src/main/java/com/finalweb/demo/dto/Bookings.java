package com.finalweb.demo.dto;

import jakarta.validation.constraints.*;
import java.math.BigDecimal;
import java.time.*;

public final class Bookings {
    private Bookings() {}

    public record Create(@NotNull LocalDate checkIn, @NotNull LocalDate checkOut, @Min(1) int guests,
                         @NotNull @DecimalMin("0.01") @Digits(integer = 12, fraction = 2) BigDecimal expectedTotal) {}
    public record Booking(Long id, Long propertyId, String propertyTitle, String propertyAddress, String guestName,
                          LocalDate checkIn, LocalDate checkOut, int guests, BigDecimal nightlyPrice, BigDecimal total,
                          String currency, String status, boolean canCancel, boolean canReview, boolean reviewed) {}
    public record ReviewInput(@Min(1) @Max(5) int rating, @Size(max = 2000) String comment) {}
    public record ReviewView(Long id, String guestName, int rating, String comment, Instant createdAt) {}
}
