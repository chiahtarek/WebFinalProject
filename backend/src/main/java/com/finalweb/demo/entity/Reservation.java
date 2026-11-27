package com.finalweb.demo.entity;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.*;
import java.time.temporal.ChronoUnit;

@Entity
@Table(name = "reservations")
public class Reservation {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    private Property property;
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    private User guest;
    private LocalDate checkIn;
    private LocalDate checkOut;
    private int guests;
    private BigDecimal nightlyPrice;
    private BigDecimal total;
    private String currency;
    private String timeZone;
    private String propertyTitle;
    private String propertyAddress;
    private Instant createdAt;
    private Instant cancelledAt;

    protected Reservation() {}

    public Reservation(Property property, User guest, LocalDate checkIn, LocalDate checkOut, int guests, Instant now,
                       String propertyAddress) {
        this.property = property;
        this.guest = guest;
        this.checkIn = checkIn;
        this.checkOut = checkOut;
        this.guests = guests;
        this.nightlyPrice = property.nightlyPrice();
        this.total = nightlyPrice.multiply(BigDecimal.valueOf(ChronoUnit.DAYS.between(checkIn, checkOut)));
        this.currency = property.currency();
        this.timeZone = property.timeZone();
        this.propertyTitle = property.title();
        this.propertyAddress = propertyAddress;
        this.createdAt = now;
    }

    private LocalDate localDate(Instant now) { return now.atZone(ZoneId.of(timeZone)).toLocalDate(); }

    public boolean canCancel(Instant now) { return cancelledAt == null && localDate(now).isBefore(checkIn); }
    public boolean completed(Instant now) { return cancelledAt == null && !localDate(now).isBefore(checkOut); }
    public void cancel(Instant now) { cancelledAt = now; }

    public Long id() { return id; }
    public Long propertyId() { return property.id(); }
    public Long guestId() { return guest.id(); }
    public String guestName() { return guest.name(); }
    public LocalDate checkIn() { return checkIn; }
    public LocalDate checkOut() { return checkOut; }
    public int guests() { return guests; }
    public BigDecimal nightlyPrice() { return nightlyPrice; }
    public BigDecimal total() { return total; }
    public String currency() { return currency; }
    public String propertyTitle() { return propertyTitle; }
    public String propertyAddress() { return propertyAddress; }
    public Instant cancelledAt() { return cancelledAt; }
}
