package com.finalweb.demo.service;

import com.finalweb.demo.dto.*;
import com.finalweb.demo.entity.*;
import com.finalweb.demo.exception.ApiException;
import com.finalweb.demo.exception.BookingPriceChanged;
import com.finalweb.demo.mapper.RentalMapper;
import com.finalweb.demo.repository.*;
import java.time.*;
import java.time.temporal.ChronoUnit;
import java.util.Objects;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.*;

@Service
public class ReservationService {
    private final PropertyRepository properties;
    private final ReservationRepository reservations;
    private final ReviewRepository reviews;
    private final UserRepository users;
    private final Clock clock;

    public ReservationService(PropertyRepository properties, ReservationRepository reservations,
                              ReviewRepository reviews, UserRepository users, Clock clock) {
        this.properties = properties;
        this.reservations = reservations;
        this.reviews = reviews;
        this.users = users;
        this.clock = clock;
    }

    @Transactional(isolation = Isolation.READ_COMMITTED)
    public Bookings.Booking book(Long propertyId, Long guestId, Bookings.Create input) {
        Property property = properties.lockById(propertyId).filter(Property::active)
                .orElseThrow(() -> ApiException.missing("Listing not found."));
        if (Objects.equals(guestId, property.ownerId())) {
            throw ApiException.forbidden("You cannot book your own listing.");
        }
        Instant now = clock.instant();
        LocalDate today = now.atZone(ZoneId.of(property.timeZone())).toLocalDate();
        long nights = ChronoUnit.DAYS.between(input.checkIn(), input.checkOut());
        if (input.checkIn().isBefore(today) || input.checkOut().isAfter(today.plusYears(5)) || nights < 1 || nights > 365) {
            throw ApiException.invalid("Pick a stay of 1 to 365 nights within the next five years.");
        }
        if (input.guests() > property.maxGuests()) throw ApiException.invalid("The listing cannot host that many guests.");
        if (reservations.existsByPropertyIdAndCancelledAtIsNullAndCheckInLessThanAndCheckOutGreaterThan(
                propertyId, input.checkOut(), input.checkIn())) {
            throw ApiException.conflict("Those dates are no longer available. Choose different dates.");
        }
        Reservation stay = new Reservation(property, users.getReferenceById(guestId), input.checkIn(),
                input.checkOut(), input.guests(), now, RentalMapper.addressLine(property.address()));
        if (stay.total().compareTo(input.expectedTotal()) != 0) {
            throw new BookingPriceChanged(property.nightlyPrice());
        }
        return RentalMapper.booking(reservations.save(stay), now, true, false);
    }

    @Transactional
    public Bookings.Booking cancel(Long id, Long guestId) {
        Reservation stay = reservations.lockByIdAndGuest(id, guestId)
                .orElseThrow(() -> ApiException.missing("Reservation not found."));
        Instant now = clock.instant();
        if (stay.cancelledAt() == null) {
            if (!stay.canCancel(now)) throw ApiException.conflict("Cancellation closes at the start of check-in day.");
            stay.cancel(now);
        }
        return RentalMapper.booking(stay, now, true, false);
    }

    @Transactional(readOnly = true)
    public PageResult<Bookings.Booking> guestHistory(Long guestId, int page, int size) {
        Instant now = clock.instant();
        return PageResult.from(reservations.findByGuestId(guestId, Pages.request(page, size)).map(stay ->
                RentalMapper.booking(stay, now, true, stay.completed(now) && reviews.existsByReservationId(stay.id()))));
    }

    @Transactional(readOnly = true)
    public PageResult<Bookings.Booking> ownerHistory(Long ownerId, int page, int size) {
        Instant now = clock.instant();
        return PageResult.from(reservations.findByPropertyOwnerId(ownerId, Pages.request(page, size))
                .map(stay -> RentalMapper.booking(stay, now, false, stay.completed(now) && reviews.existsByReservationId(stay.id()))));
    }
}
