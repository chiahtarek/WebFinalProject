package com.finalweb.demo.controller;

import com.finalweb.demo.dto.*;
import com.finalweb.demo.security.RentalSession;
import com.finalweb.demo.service.*;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/owner")
public class OwnerController {
    private final ListingService listings;
    private final ReservationService reservations;

    public OwnerController(ListingService listings, ReservationService reservations) {
        this.listings = listings;
        this.reservations = reservations;
    }

    @GetMapping("/properties")
    PageResult<Listings.Listing> listings(Authentication auth, @RequestParam(defaultValue = "0") int page,
                                          @RequestParam(defaultValue = "12") int size) {
        return listings.owned(RentalSession.userId(auth), page, size);
    }

    @PostMapping("/properties")
    @ResponseStatus(HttpStatus.CREATED)
    Listings.Listing create(Authentication auth, @Valid @RequestBody Listings.Edit input) {
        return listings.create(RentalSession.userId(auth), input);
    }

    @PatchMapping("/properties/{id}")
    Listings.Listing edit(@PathVariable Long id, Authentication auth, @Valid @RequestBody Listings.Edit input) {
        return listings.edit(id, RentalSession.userId(auth), input);
    }

    @DeleteMapping("/properties/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void archive(@PathVariable Long id, Authentication auth) { listings.archive(id, RentalSession.userId(auth)); }

    @GetMapping("/reservations")
    PageResult<Bookings.Booking> reservations(Authentication auth, @RequestParam(defaultValue = "0") int page,
                                              @RequestParam(defaultValue = "12") int size) {
        return reservations.ownerHistory(RentalSession.userId(auth), page, size);
    }
}
