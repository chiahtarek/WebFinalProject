package com.finalweb.demo.mapper;

import com.finalweb.demo.dto.*;
import com.finalweb.demo.entity.*;
import com.finalweb.demo.repository.ReviewRepository.RatingSummary;
import java.time.Instant;
import java.util.Objects;
import java.util.stream.Collectors;
import java.util.stream.Stream;

public final class RentalMapper {
    private RentalMapper() {}

    public static Accounts.Profile profile(User user) {
        Coordinates point = user.coordinates();
        Accounts.Location location = point == null ? null
                : new Accounts.Location(user.locationLabel(), point.latitude(), point.longitude());
        return new Accounts.Profile(user.id(), user.name(), user.email(), user.role(), location);
    }

    public static Listings.Listing listing(Property property, Coordinates origin, RatingSummary rating) {
        return new Listings.Listing(property.id(), property.ownerId(), property.title(), property.description(),
                property.nightlyPrice(), property.currency(), property.maxGuests(), property.timeZone(),
                property.active(), property.address(), property.coordinates(), property.photos(),
                origin == null ? null : origin.kilometersTo(property.coordinates()),
                rating == null ? null : rating.getAverageRating(), rating == null ? 0 : rating.getReviewCount());
    }

    public static Bookings.Booking booking(Reservation stay, Instant now, boolean guestView, boolean reviewed) {
        String status = stay.cancelledAt() != null ? "CANCELLED" : stay.completed(now) ? "COMPLETED" : "CONFIRMED";
        return new Bookings.Booking(stay.id(), stay.propertyId(), stay.propertyTitle(), stay.propertyAddress(),
                stay.guestName(), stay.checkIn(), stay.checkOut(), stay.guests(), stay.nightlyPrice(), stay.total(),
                stay.currency(), status, guestView && stay.canCancel(now),
                guestView && stay.completed(now) && !reviewed, reviewed);
    }

    public static Bookings.ReviewView review(Review review) {
        return new Bookings.ReviewView(review.id(), review.guestName(), review.rating(), review.comment(), review.createdAt());
    }

    public static String addressLine(Address address) {
        return Stream.of(address.street(), address.unit(), address.neighborhood(), address.city(),
                        address.region(), address.postalCode(), address.country())
                .filter(Objects::nonNull).filter(value -> !value.isBlank()).collect(Collectors.joining(", "));
    }
}
