package com.finalweb.demo.controller;

import com.finalweb.demo.dto.*;
import com.finalweb.demo.security.RentalSession;
import com.finalweb.demo.service.*;
import jakarta.validation.Valid;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/properties")
public class ListingController {
    private final ListingService listings;
    private final ReviewService reviews;

    public ListingController(ListingService listings, ReviewService reviews) {
        this.listings = listings;
        this.reviews = reviews;
    }

    @GetMapping
    PageResult<Listings.Listing> search(@Valid @ModelAttribute Listings.Search filters, Authentication auth,
                                       @RequestParam(defaultValue = "0") int page,
                                       @RequestParam(defaultValue = "12") int size) {
        return listings.search(filters, RentalSession.userId(auth), page, size);
    }

    @GetMapping("/{id}")
    Listings.Listing details(@PathVariable Long id, Authentication auth) {
        return listings.details(id, RentalSession.userId(auth));
    }

    @GetMapping("/{id}/reviews")
    PageResult<Bookings.ReviewView> reviews(@PathVariable Long id, @RequestParam(defaultValue = "0") int page,
                                          @RequestParam(defaultValue = "12") int size) {
        return reviews.forProperty(id, page, size);
    }
}
