package com.finalweb.demo.config;

import com.finalweb.demo.security.GoogleSignIn;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.context.annotation.*;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.oauth2.client.*;
import org.springframework.security.oauth2.client.registration.ClientRegistrationRepository;
import org.springframework.security.oauth2.client.web.*;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.context.*;
import org.springframework.security.web.csrf.*;

@Configuration
public class SecurityConfig {
    @Bean
    SecurityContextRepository securityContextRepository() { return new HttpSessionSecurityContextRepository(); }

    @Bean
    CsrfTokenRepository csrfTokenRepository() { return new HttpSessionCsrfTokenRepository(); }

    @Bean
    SecurityFilterChain securityFilterChain(HttpSecurity http, SecurityContextRepository security,
                                           CsrfTokenRepository csrf, GoogleSignIn google,
                                           ObjectProvider<ClientRegistrationRepository> clients) {
        http.securityContext(context -> context.securityContextRepository(security))
                .csrf(config -> config.csrfTokenRepository(csrf))
                .requestCache(AbstractHttpConfigurer::disable)
                .authorizeHttpRequests(auth -> auth
                        .requestMatchers(HttpMethod.GET, "/api/status", "/api/auth/csrf", "/api/properties",
                                "/api/properties/*", "/api/properties/*/reviews", "/api/listing-distance", "/oauth2/**", "/login/oauth2/**").permitAll()
                        .requestMatchers(HttpMethod.POST, "/api/auth/login", "/api/auth/register",
                                "/api/auth/google/complete-registration").permitAll()
                        .requestMatchers("/error").permitAll()
                        .requestMatchers("/api/owner/**").access((identity, context) ->
                                new org.springframework.security.authorization.AuthorizationDecision(
                                        com.finalweb.demo.security.RentalSession.userId(identity.get()) != null
                                        && identity.get().getAuthorities().stream().anyMatch(a -> a.getAuthority().equals("ROLE_OWNER"))))
                        .anyRequest().access((identity, context) ->
                                new org.springframework.security.authorization.AuthorizationDecision(
                                        com.finalweb.demo.security.RentalSession.userId(identity.get()) != null)))
                .exceptionHandling(errors -> errors
                        .authenticationEntryPoint((req, res, ex) -> error(res, 401, "Sign in to continue."))
                        .accessDeniedHandler((req, res, ex) -> error(res, 403,
                                ex instanceof CsrfException ? "Session token expired. Refresh and try again." : "This action is not allowed.")))
                .logout(logout -> logout.logoutUrl("/api/auth/logout")
                        .deleteCookies("JSESSIONID")
                        .logoutSuccessHandler((req, res, identity) -> res.setStatus(204)));
        ClientRegistrationRepository registrations = clients.getIfAvailable();
        if (registrations != null) {
            http.oauth2Login(oauth -> oauth.clientRegistrationRepository(registrations)
                    .authorizedClientRepository(new OAuth2AuthorizedClientRepository() {
                        @Override
                        public <T extends OAuth2AuthorizedClient> T loadAuthorizedClient(String id,
                                org.springframework.security.core.Authentication authentication,
                                jakarta.servlet.http.HttpServletRequest request) { return null; }
                        @Override
                        public void saveAuthorizedClient(OAuth2AuthorizedClient client,
                                org.springframework.security.core.Authentication authentication,
                                jakarta.servlet.http.HttpServletRequest request, HttpServletResponse response) {}
                        @Override
                        public void removeAuthorizedClient(String id,
                                org.springframework.security.core.Authentication authentication,
                                jakarta.servlet.http.HttpServletRequest request, HttpServletResponse response) {}
                    })
                    .successHandler(google)
                    .failureHandler((request, response, error) -> response.sendRedirect("/login?google=failed")));
        }
        return http.build();
    }

    private void error(HttpServletResponse response, int status, String detail) throws java.io.IOException {
        response.setStatus(status);
        response.setContentType("application/problem+json");
        response.getWriter().write("{\"status\":" + status + ",\"detail\":\"" + detail + "\"}");
    }
}
