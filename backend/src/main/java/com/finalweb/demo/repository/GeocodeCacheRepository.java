package com.finalweb.demo.repository;

import com.finalweb.demo.entity.GeocodeCache;
import org.springframework.data.jpa.repository.JpaRepository;

public interface GeocodeCacheRepository extends JpaRepository<GeocodeCache, String> {}
