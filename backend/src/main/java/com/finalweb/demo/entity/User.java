package com.finalweb.demo.entity;

import jakarta.persistence.*;
import java.time.Instant;

@Entity
@Table(name = "users")
public class User {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    private String name;
    private String email;
    private String passwordHash;
    @Enumerated(EnumType.STRING)
    private Role role;
    private String locationLabel;
    @Embedded
    private Coordinates coordinates;
    private Instant createdAt = Instant.now();
    private Instant updatedAt = createdAt;
    @Version
    private long version;

    protected User() {}

    public User(String name, String email, String passwordHash, Role role) {
        this.name = name;
        this.email = email;
        this.passwordHash = passwordHash;
        this.role = role;
    }

    public Long id() { return id; }
    public String name() { return name; }
    public String email() { return email; }
    public String passwordHash() { return passwordHash; }
    public Role role() { return role; }
    public String locationLabel() { return locationLabel; }
    public Coordinates coordinates() { return coordinates; }

    public void rename(String name) {
        this.name = name;
        updatedAt = Instant.now();
    }

    public void setLocation(String label, Coordinates coordinates) {
        this.locationLabel = label;
        this.coordinates = coordinates;
        updatedAt = Instant.now();
    }
}
