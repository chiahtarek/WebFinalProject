package com.finalweb.demo.repository;

import com.finalweb.demo.entity.Reservation;
import jakarta.persistence.LockModeType;
import java.time.LocalDate;
import java.util.Optional;
import org.springframework.data.domain.*;
import org.springframework.data.jpa.repository.*;

public interface ReservationRepository extends JpaRepository<Reservation, Long> {
    Page<Reservation> findByGuestId(Long guestId, Pageable page);
    Page<Reservation> findByPropertyOwnerId(Long ownerId, Pageable page);
    boolean existsByPropertyIdAndCancelledAtIsNullAndCheckInLessThanAndCheckOutGreaterThan(
            Long propertyId, LocalDate checkOut, LocalDate checkIn);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select r from Reservation r where r.id = :id and r.guest.id = :guestId")
    Optional<Reservation> lockByIdAndGuest(Long id, Long guestId);
}
