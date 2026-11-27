package com.finalweb.demo.security;

import com.finalweb.demo.dto.Accounts;
import com.finalweb.demo.exception.ApiException;
import com.finalweb.demo.service.AccountService.GoogleAccount;
import jakarta.servlet.http.*;
import java.time.Instant;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.context.SecurityContextRepository;
import org.springframework.security.web.csrf.CsrfTokenRepository;
import org.springframework.stereotype.Component;

@Component
public class RentalSession {
    private record Pending(GoogleAccount account, Instant expires) {}
    private static final String GOOGLE_PENDING = "rental.google.pending";
    private final SecurityContextRepository security;
    private final CsrfTokenRepository csrf;

    public RentalSession(SecurityContextRepository security, CsrfTokenRepository csrf) {
        this.security = security;
        this.csrf = csrf;
    }

    public static Long userId(Authentication authentication) {
        return authentication != null && authentication.getPrincipal() instanceof Long id ? id : null;
    }

    public void signIn(Accounts.Profile account, HttpServletRequest request, HttpServletResponse response) {
        rotate(request, response);
        var context = SecurityContextHolder.createEmptyContext();
        context.setAuthentication(UsernamePasswordAuthenticationToken.authenticated(account.id(), null,
                List.of(new SimpleGrantedAuthority("ROLE_" + account.role().name()))));
        SecurityContextHolder.setContext(context);
        security.saveContext(context, request, response);
    }

    public void beginGoogle(GoogleAccount account, HttpServletRequest request, HttpServletResponse response) {
        resetGoogle(request, response);
        request.getSession().setAttribute(GOOGLE_PENDING, new Pending(account, Instant.now().plusSeconds(600)));
    }

    public GoogleAccount pendingGoogle(HttpServletRequest request) {
        var session = request.getSession(false);
        if (session != null && session.getAttribute(GOOGLE_PENDING) instanceof Pending pending
                && pending.expires().isAfter(Instant.now())) return pending.account();
        throw new ApiException(HttpStatus.UNAUTHORIZED, "Start Google sign-in again to finish registration.");
    }

    public void resetGoogle(HttpServletRequest request, HttpServletResponse response) {
        SecurityContextHolder.clearContext();
        security.saveContext(SecurityContextHolder.createEmptyContext(), request, response);
        rotate(request, response);
    }

    private void rotate(HttpServletRequest request, HttpServletResponse response) {
        request.getSession();
        request.changeSessionId();
        request.getSession().removeAttribute(GOOGLE_PENDING);
        csrf.saveToken(null, request, response);
    }
}
