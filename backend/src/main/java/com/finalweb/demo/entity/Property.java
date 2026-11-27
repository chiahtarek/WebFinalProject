package com.finalweb.demo.entity;

import jakarta.annotation.Nullable;
import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.*;

@Entity
@Table(name = "properties")
public class Property {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    private User owner;
    private String title;
    private String description;
    private BigDecimal nightlyPrice;
    private String currency;
    private int maxGuests;
    private String timeZone;
    private boolean active = true;
    @Embedded
    private Address address;
    @Embedded
    private Coordinates coordinates;
    @ElementCollection
    @CollectionTable(name = "property_images", joinColumns = @JoinColumn(name = "property_id"))
    @OrderColumn(name = "display_order")
    @Column(name = "photo_url", nullable = false, columnDefinition = "LONGTEXT")
    private List<String> photos = new ArrayList<>();
    private Instant createdAt = Instant.now();
    private Instant updatedAt = createdAt;
    @Version
    private long version;

    protected Property() {}

    public Property(User owner, String currency) {
        this.owner = owner;
        this.currency = currency;
    }

    public void update(String title, String description, BigDecimal price, int guests, String timeZone,
                       Address address, Coordinates coordinates, List<String> photos) {
        this.title = title;
        this.description = description;
        this.nightlyPrice = price;
        this.maxGuests = guests;
        this.timeZone = timeZone;
        this.address = address;
        this.coordinates = coordinates;
        this.photos.clear();
        this.photos.addAll(photos);
        updatedAt = Instant.now();
    }

    public void archive() {
        active = false;
        updatedAt = Instant.now();
    }

    public Long id() { return id; }
    public Long ownerId() { return owner.id(); }
    public String title() { return title; }
    public String description() { return description; }
    public BigDecimal nightlyPrice() { return nightlyPrice; }
    public String currency() { return currency; }
    public int maxGuests() { return maxGuests; }
    public String timeZone() { return timeZone; }
    public boolean active() { return active; }
    public Address address() { return address; }
    public Coordinates coordinates() { return coordinates; }
    public List<String> photos() { return List.copyOf(photos); }
    public long version() { return version; }
}
