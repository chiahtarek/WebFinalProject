package com.finalweb.demo.repository;

import com.finalweb.demo.entity.OAuthIdentity;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface OAuthIdentityRepository extends JpaRepository<OAuthIdentity, Long> {
    Optional<OAuthIdentity> findByIssuerAndSubject(String issuer, String subject);
}
