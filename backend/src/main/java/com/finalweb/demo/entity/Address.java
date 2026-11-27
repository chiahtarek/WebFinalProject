package com.finalweb.demo.entity;

import jakarta.persistence.Embeddable;
import jakarta.validation.constraints.*;

@Embeddable
public record Address(
        @NotBlank @Size(max = 160) String street,
        @Size(max = 40) String unit,
        @Size(max = 100) String neighborhood,
        @NotBlank @Size(max = 100) String city,
        @NotBlank @Size(max = 100) String region,
        @NotBlank @Size(max = 24) String postalCode,
        @NotBlank @Pattern(regexp = "[A-Za-z]{2}") String country
) {}
