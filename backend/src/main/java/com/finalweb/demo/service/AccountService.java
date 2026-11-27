package com.finalweb.demo.service;

import com.finalweb.demo.dto.Accounts;
import com.finalweb.demo.entity.*;
import com.finalweb.demo.exception.ApiException;
import com.finalweb.demo.integration.nominatim.Geocoder;
import com.finalweb.demo.mapper.RentalMapper;
import com.finalweb.demo.repository.*;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.Locale;
import java.util.Optional;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AccountService {
    public record GoogleAccount(String issuer, String subject, String email, String name) {}

    private final UserRepository users;
    private final OAuthIdentityRepository identities;
    private final PasswordEncoder passwords;
    private final Geocoder geocoder;
    private final String dummyPassword;

    public AccountService(UserRepository users, OAuthIdentityRepository identities, PasswordEncoder passwords,
                          Geocoder geocoder) {
        this.users = users;
        this.identities = identities;
        this.passwords = passwords;
        this.geocoder = geocoder;
        this.dummyPassword = passwords.encode("dummy-password-for-login-timing");
    }

    @Transactional
    public Accounts.Profile register(Accounts.Registration input) {
        if (input.password().getBytes(StandardCharsets.UTF_8).length > 72) {
            throw ApiException.invalid("Use a password of at most 72 UTF-8 bytes.");
        }
        return RentalMapper.profile(create(input.name(), input.email(), passwords.encode(input.password()), input.role()));
    }

    @Transactional(readOnly = true)
    public Accounts.Profile login(Accounts.Login input) {
        User user = users.findByEmail(normalize(input.email())).orElse(null);
        String hash = user == null || user.passwordHash() == null ? dummyPassword : user.passwordHash();
        if (input.password().getBytes(StandardCharsets.UTF_8).length > 72
                || !passwords.matches(input.password(), hash) || user == null || user.passwordHash() == null) {
            throw new BadCredentialsException("Invalid credentials");
        }
        return RentalMapper.profile(user);
    }

    @Transactional(readOnly = true)
    public Optional<Accounts.Profile> findGoogle(GoogleAccount account) {
        return identities.findByIssuerAndSubject(account.issuer(), account.subject())
                .map(identity -> RentalMapper.profile(identity.user()));
    }

    @Transactional
    public Accounts.Profile registerGoogle(GoogleAccount account, Role role) {
        User user = create(account.name(), account.email(), null, role);
        identities.save(new OAuthIdentity(user, account.issuer(), account.subject()));
        return RentalMapper.profile(user);
    }

    @Transactional(readOnly = true)
    public Accounts.Profile profile(Long id) { return RentalMapper.profile(requireUser(id)); }

    @Transactional
    public Accounts.Profile rename(Long id, Accounts.Rename input) {
        User user = requireUser(id);
        user.rename(input.name().strip());
        return RentalMapper.profile(user);
    }

    public Accounts.Profile locate(Long id, Accounts.Location input) {
        User user = requireUser(id);
        String label = input.label() == null ? null : input.label().strip();
        Coordinates point = pointFor(input, label, user);
        user.setLocation(label, point);
        return RentalMapper.profile(users.save(user));
    }

    @Transactional
    public Accounts.Location saveBrowserLocation(Long id, Coordinates coordinates) {
        if (users.updateBrowserLocation(id, coordinates, Instant.now()) == 0) {
            throw ApiException.missing("Account not found.");
        }
        return new Accounts.Location("Current location", coordinates.latitude(), coordinates.longitude());
    }

    @Transactional
    public void clearLocation(Long id) { requireUser(id).setLocation(null, null); }

    private Coordinates pointFor(Accounts.Location input, String label, User user) {
        if ((input.latitude() == null) != (input.longitude() == null)) {
            throw ApiException.invalid("Provide both latitude and longitude.");
        }
        if (input.latitude() != null) {
            try {
                return new Coordinates(input.latitude(), input.longitude());
            } catch (IllegalArgumentException error) {
                throw ApiException.invalid(error.getMessage());
            }
        }
        if (label == null || label.isBlank()) throw ApiException.invalid("Enter a city or neighborhood.");
        if (label.equalsIgnoreCase(user.locationLabel()) && user.coordinates() != null) return user.coordinates();
        return geocoder.locality(label);
    }

    private User create(String name, String email, String password, Role role) {
        String normalized = normalize(email);
        if (users.existsByEmail(normalized)) {
            throw ApiException.conflict("An account already uses this email. Sign in with your existing method.");
        }
        return users.save(new User(name.strip(), normalized, password, role));
    }

    private User requireUser(Long id) {
        return users.findById(id).orElseThrow(() -> ApiException.missing("Account not found."));
    }

    private String normalize(String email) { return email.strip().toLowerCase(Locale.ROOT); }
}
