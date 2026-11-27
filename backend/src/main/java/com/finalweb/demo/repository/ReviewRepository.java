package com.finalweb.demo.repository;

import com.finalweb.demo.entity.Review;
import org.springframework.data.domain.*;
import org.springframework.data.jpa.repository.*;

public interface ReviewRepository extends JpaRepository<Review, Long> {
    boolean existsByReservationId(Long reservationId);
    Page<Review> findByReservationPropertyId(Long propertyId, Pageable page);

    interface RatingSummary {
        Double getAverageRating();
        long getReviewCount();
    }

    @Query("""
        select avg(r.rating) as averageRating, count(r) as reviewCount
        from Review r where r.reservation.property.id = :propertyId
        """)
    RatingSummary summarize(Long propertyId);
}
