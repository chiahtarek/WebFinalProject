package com.finalweb.demo.repository;

import com.finalweb.demo.entity.Property;
import jakarta.persistence.LockModeType;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Optional;
import org.springframework.data.domain.*;
import org.springframework.data.jpa.repository.*;

public interface PropertyRepository extends JpaRepository<Property, Long> {
    Optional<Property> findByIdAndActiveTrue(Long id);
    Page<Property> findByOwnerIdAndActiveTrue(Long ownerId, Pageable page);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select p from Property p where p.id = :id")
    Optional<Property> lockById(Long id);

    @Query("""
        select p from Property p where p.active = true
          and (:city is null or lower(p.address.city) = :city)
          and (:neighborhood is null or lower(p.address.neighborhood) = :neighborhood)
          and (:minPrice is null or p.nightlyPrice >= :minPrice)
          and (:maxPrice is null or p.nightlyPrice <= :maxPrice)
          and (:guests is null or p.maxGuests >= :guests)
          and (:checkIn is null or not exists (
            select r.id from Reservation r where r.property = p and r.cancelledAt is null
              and r.checkIn < :checkOut and r.checkOut > :checkIn))
        """)
    Page<Property> search(String city, String neighborhood, BigDecimal minPrice, BigDecimal maxPrice,
                          Integer guests, LocalDate checkIn, LocalDate checkOut, Pageable page);
}
