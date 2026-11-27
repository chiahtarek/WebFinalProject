package com.finalweb.demo.entity;

import jakarta.persistence.*;
import java.time.Instant;

@Entity
@Table(name = "reviews")
public class Review {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @OneToOne(fetch = FetchType.LAZY, optional = false)
    private Reservation reservation;
    private int rating;
    private String comment;
    private Instant createdAt;

    protected Review() {}

    public Review(Reservation reservation, int rating, String comment, Instant now) {
        this.reservation = reservation;
        this.rating = rating;
        this.comment = comment;
        this.createdAt = now;
    }

    public Long id() { return id; }
    public String guestName() { return reservation.guestName(); }
    public int rating() { return rating; }
    public String comment() { return comment; }
    public Instant createdAt() { return createdAt; }
}
