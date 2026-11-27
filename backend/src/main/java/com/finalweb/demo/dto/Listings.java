package com.finalweb.demo.dto;

import com.finalweb.demo.entity.Address;
import com.finalweb.demo.entity.Coordinates;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import org.springframework.format.annotation.DateTimeFormat;
import static org.springframework.format.annotation.DateTimeFormat.ISO.DATE;

public final class Listings {
    private Listings() {}

    public record Edit(@NotBlank @Size(max = 120) String title,
                       @NotBlank @Size(max = 4000) String description,
                       @NotNull @DecimalMin("0.01") @Digits(integer = 8, fraction = 2) BigDecimal nightlyPrice,
                       @Min(1) @Max(100) int maxGuests,
                       @NotBlank @Size(max = 100) String timeZone,
                       @NotNull @Valid Address address,
                       @Size(max = 12) List<@NotNull String> photos) {
        public Edit {
            if (photos == null) photos = List.of();
        }
    }
    public record Search(@Size(max = 100) String city, @Size(max = 100) String neighborhood,
                         @PositiveOrZero BigDecimal minPrice, @PositiveOrZero BigDecimal maxPrice,
                         @Min(1) @Max(100) Integer guests, @DateTimeFormat(iso = DATE) LocalDate checkIn,
                         @DateTimeFormat(iso = DATE) LocalDate checkOut) {}
    public record Listing(Long id, Long ownerId, String title, String description, BigDecimal nightlyPrice,
                          String currency, int maxGuests, String timeZone, boolean active, Address address,
                          Coordinates coordinates, List<String> photos, Double distanceKm, Double averageRating,
                          long reviewCount) {}
}
