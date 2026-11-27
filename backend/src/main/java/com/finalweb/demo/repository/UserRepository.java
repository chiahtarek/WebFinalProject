package com.finalweb.demo.repository;

import com.finalweb.demo.entity.Coordinates;
import com.finalweb.demo.entity.User;
import java.time.Instant;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;

public interface UserRepository extends JpaRepository<User, Long> {
    Optional<User> findByEmail(String email);
    boolean existsByEmail(String email);

    @Modifying
    @Query("""
            update User u set u.coordinates = :coordinates, u.locationLabel = 'Current location',
                u.updatedAt = :updatedAt, u.version = u.version + 1 where u.id = :id
            """)
    int updateBrowserLocation(Long id, Coordinates coordinates, Instant updatedAt);
}
