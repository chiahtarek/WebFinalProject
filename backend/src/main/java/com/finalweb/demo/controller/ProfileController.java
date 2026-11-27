package com.finalweb.demo.controller;

import com.finalweb.demo.dto.Accounts;
import com.finalweb.demo.security.RentalSession;
import com.finalweb.demo.service.AccountService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/me")
public class ProfileController {
    private final AccountService accounts;

    public ProfileController(AccountService accounts) { this.accounts = accounts; }

    @GetMapping
    Accounts.Profile profile(Authentication auth) { return accounts.profile(RentalSession.userId(auth)); }

    @PatchMapping
    Accounts.Profile rename(Authentication auth, @Valid @RequestBody Accounts.Rename input) {
        return accounts.rename(RentalSession.userId(auth), input);
    }

    @PutMapping("/location")
    Accounts.Profile locate(Authentication auth, @Valid @RequestBody Accounts.Location input) {
        return accounts.locate(RentalSession.userId(auth), input);
    }

    @DeleteMapping("/location")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void clearLocation(Authentication auth) { accounts.clearLocation(RentalSession.userId(auth)); }
}
