package com.finalweb.demo.controller;

import com.finalweb.demo.dto.*;
import com.finalweb.demo.security.RentalSession;
import com.finalweb.demo.service.*;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api")
public class ReservationController {
    private final ReservationService reservations;
    private final ReviewService reviews;

    public ReservationController(ReservationService reservations, ReviewService reviews) {
        this.reservations = reservations;
        this.reviews = reviews;
    }

    @PostMapping("/properties/{id}/reservations")
    @ResponseStatus(HttpStatus.CREATED)
    Bookings.Booking book(@PathVariable Long id, Authentication auth, @Valid @RequestBody Bookings.Create input) {
        return reservations.book(id, RentalSession.userId(auth), input);
    }

    @GetMapping("/me/reservations")
    PageResult<Bookings.Booking> history(Authentication auth, @RequestParam(defaultValue = "0") int page,
                                         @RequestParam(defaultValue = "12") int size) {
        return reservations.guestHistory(RentalSession.userId(auth), page, size);
    }

    @PostMapping("/me/reservations/{id}/cancel")
    Bookings.Booking cancel(@PathVariable Long id, Authentication auth) {
        return reservations.cancel(id, RentalSession.userId(auth));
    }

    @PostMapping("/me/reservations/{id}/review")
    @ResponseStatus(HttpStatus.CREATED)
    Bookings.ReviewView review(@PathVariable Long id, Authentication auth, @Valid @RequestBody Bookings.ReviewInput input) {
        return reviews.create(id, RentalSession.userId(auth), input);
    }
}
