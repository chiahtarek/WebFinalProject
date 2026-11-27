package com.finalweb.demo.security;

import com.finalweb.demo.service.AccountService;
import com.finalweb.demo.service.AccountService.GoogleAccount;
import jakarta.servlet.http.*;
import java.io.IOException;
import org.springframework.security.core.Authentication;
import org.springframework.security.oauth2.core.oidc.user.OidcUser;
import org.springframework.security.web.authentication.AuthenticationSuccessHandler;
import org.springframework.stereotype.Component;

@Component
public class GoogleSignIn implements AuthenticationSuccessHandler {
    private final RentalSession sessions;
    private final AccountService accounts;

    public GoogleSignIn(RentalSession sessions, AccountService accounts) {
        this.sessions = sessions;
        this.accounts = accounts;
    }

    @Override
    public void onAuthenticationSuccess(HttpServletRequest request, HttpServletResponse response,
                                        Authentication authentication) throws IOException {
        OidcUser google = (OidcUser) authentication.getPrincipal();
        String email = google.getEmail();
        String name = google.getFullName();
        String subject = google.getSubject();
        if (!Boolean.TRUE.equals(google.getEmailVerified()) || email == null || email.isBlank()
                || email.length() > 254 || subject == null || subject.isBlank() || subject.length() > 255) {
            sessions.resetGoogle(request, response);
            response.sendRedirect("/login?google=unverified");
            return;
        }
        if (name == null || name.isBlank()) name = email.split("@", 2)[0];
        GoogleAccount identity = new GoogleAccount(google.getIssuer().toString(), subject,
                email, name.substring(0, Math.min(name.length(), 100)));
        var account = accounts.findGoogle(identity);
        if (account.isPresent()) {
            sessions.signIn(account.get(), request, response);
            response.sendRedirect("/stays");
        } else {
            sessions.beginGoogle(identity, request, response);
            response.sendRedirect("/complete-registration");
        }
    }
}
