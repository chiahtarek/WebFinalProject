package com.finalweb.demo.entity;

import jakarta.persistence.*;

@Entity
@Table(name = "oauth_identities")
public class OAuthIdentity {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    private User user;
    private String issuer;
    private String subject;

    protected OAuthIdentity() {}

    public OAuthIdentity(User user, String issuer, String subject) {
        this.user = user;
        this.issuer = issuer;
        this.subject = subject;
    }

    public User user() { return user; }
}
