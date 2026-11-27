package com.finalweb.demo.controller;

import com.finalweb.demo.dto.Accounts;
import com.finalweb.demo.security.RentalSession;
import com.finalweb.demo.service.AccountService;
import jakarta.servlet.http.*;
import jakarta.validation.Valid;
import java.util.Map;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.http.HttpStatus;
import org.springframework.security.oauth2.client.registration.ClientRegistrationRepository;
import org.springframework.security.web.csrf.CsrfToken;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api")
public class AuthController {
    private final AccountService accounts;
    private final RentalSession sessions;
    private final ObjectProvider<ClientRegistrationRepository> clients;

    public AuthController(AccountService accounts, RentalSession sessions,
                          ObjectProvider<ClientRegistrationRepository> clients) {
        this.accounts = accounts;
        this.sessions = sessions;
        this.clients = clients;
    }

    @GetMapping("/status")
    Map<String, Object> status() {
        var registrations = clients.getIfAvailable();
        return Map.of("status", "up", "googleEnabled",
                registrations != null && registrations.findByRegistrationId("google") != null);
    }

    @GetMapping("/auth/csrf")
    Map<String, String> csrf(CsrfToken token) {
        return Map.of("header", token.getHeaderName(), "token", token.getToken());
    }

    @PostMapping("/auth/register")
    @ResponseStatus(HttpStatus.CREATED)
    Accounts.Profile register(@Valid @RequestBody Accounts.Registration input,
                              HttpServletRequest request, HttpServletResponse response) {
        Accounts.Profile profile = accounts.register(input);
        sessions.signIn(profile, request, response);
        return profile;
    }

    @PostMapping("/auth/login")
    Accounts.Profile login(@Valid @RequestBody Accounts.Login input,
                           HttpServletRequest request, HttpServletResponse response) {
        Accounts.Profile profile = accounts.login(input);
        sessions.signIn(profile, request, response);
        return profile;
    }

    @PostMapping("/auth/google/complete-registration")
    @ResponseStatus(HttpStatus.CREATED)
    Accounts.Profile registerWithGoogle(@Valid @RequestBody Accounts.GoogleRegistration input,
                                        HttpServletRequest request, HttpServletResponse response) {
        Accounts.Profile profile = accounts.registerGoogle(sessions.pendingGoogle(request), input.role());
        sessions.signIn(profile, request, response);
        return profile;
    }
}
