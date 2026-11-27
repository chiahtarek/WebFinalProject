package com.finalweb.demo.service;

import com.finalweb.demo.dto.*;
import com.finalweb.demo.entity.*;
import com.finalweb.demo.exception.ApiException;
import com.finalweb.demo.mapper.RentalMapper;
import com.finalweb.demo.repository.*;
import java.time.Clock;
import java.time.Instant;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ReviewService {
    private final ReviewRepository reviews;
    private final ReservationRepository reservations;
    private final PropertyRepository properties;
    private final Clock clock;

    public ReviewService(ReviewRepository reviews, ReservationRepository reservations, PropertyRepository properties,
                         Clock clock) {
        this.reviews = reviews;
        this.reservations = reservations;
        this.properties = properties;
        this.clock = clock;
    }

    @Transactional
    public Bookings.ReviewView create(Long reservationId, Long guest, Bookings.ReviewInput input) {
        Reservation stay = reservations.lockByIdAndGuest(reservationId, guest)
                .orElseThrow(() -> ApiException.missing("Reservation not found."));
        Instant now = clock.instant();
        if (!stay.completed(now)) throw ApiException.conflict("You can review this reservation after checkout.");
        if (reviews.existsByReservationId(reservationId)) throw ApiException.conflict("You have already reviewed this stay.");
        String comment = input.comment() == null ? null : input.comment().strip();
        return RentalMapper.review(reviews.save(new Review(stay, input.rating(), comment, now)));
    }

    @Transactional(readOnly = true)
    public PageResult<Bookings.ReviewView> forProperty(Long propertyId, int page, int size) {
        properties.findByIdAndActiveTrue(propertyId).orElseThrow(() -> ApiException.missing("Listing not found."));
        return PageResult.from(reviews.findByReservationPropertyId(propertyId, Pages.request(page, size))
                .map(RentalMapper::review));
    }
}
