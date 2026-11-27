package com.finalweb.demo.config;

import com.finalweb.demo.dto.Accounts;
import com.finalweb.demo.entity.Coordinates;
import com.finalweb.demo.exception.ApiException;
import com.finalweb.demo.security.RentalSession;
import com.finalweb.demo.service.AccountService;
import com.finalweb.demo.service.ListingService;
import jakarta.servlet.http.HttpSession;
import java.util.Map;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.server.ServerHttpRequest;
import org.springframework.http.server.ServerHttpResponse;
import org.springframework.http.server.ServletServerHttpRequest;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.web.context.HttpSessionSecurityContextRepository;
import org.springframework.web.socket.CloseStatus;
import org.springframework.web.socket.TextMessage;
import org.springframework.web.socket.WebSocketHandler;
import org.springframework.web.socket.WebSocketSession;
import org.springframework.web.socket.config.annotation.EnableWebSocket;
import org.springframework.web.socket.config.annotation.WebSocketConfigurer;
import org.springframework.web.socket.config.annotation.WebSocketHandlerRegistry;
import org.springframework.web.socket.handler.TextWebSocketHandler;
import org.springframework.web.socket.server.HandshakeInterceptor;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.ObjectMapper;

@Configuration
@EnableWebSocket
public class ListingDistanceSocketConfig implements WebSocketConfigurer {
    private static final String HTTP_SESSION = ListingDistanceSocketConfig.class.getName();

    private record Position(Long listingId, Double latitude, Double longitude) {}
    private record Distance(Double distanceKm, Accounts.Location savedLocation, String error) {}

    private final ListingService listings;
    private final AccountService accounts;
    private final ObjectMapper json;

    public ListingDistanceSocketConfig(ListingService listings, AccountService accounts, ObjectMapper json) {
        this.listings = listings;
        this.accounts = accounts;
        this.json = json;
    }

    @Override
    public void registerWebSocketHandlers(WebSocketHandlerRegistry registry) {
        registry.addHandler(new TextWebSocketHandler() {
            @Override
            public void afterConnectionEstablished(WebSocketSession session) {
                session.setTextMessageSizeLimit(1024);
            }

            @Override
            protected void handleTextMessage(WebSocketSession session, TextMessage message) throws Exception {
                Distance result;
                try {
                    Position position = json.readValue(message.getPayload(), Position.class);
                    if (position == null || position.listingId() == null || position.listingId() <= 0
                            || position.latitude() == null || position.longitude() == null) {
                        session.close(CloseStatus.BAD_DATA);
                        return;
                    }
                    Coordinates origin = new Coordinates(position.latitude(), position.longitude());
                    Double distanceKm = listings.distanceTo(position.listingId(), origin);
                    Long userId = signedInUser(session);
                    Accounts.Location savedLocation = userId == null ? null : accounts.saveBrowserLocation(userId, origin);
                    result = new Distance(distanceKm, savedLocation, null);
                } catch (JacksonException | IllegalArgumentException invalid) {
                    session.close(CloseStatus.BAD_DATA);
                    return;
                } catch (ApiException unavailable) {
                    result = new Distance(null, null, "Listing distance is unavailable.");
                }
                session.sendMessage(new TextMessage(json.writeValueAsString(result)));
            }
        }, "/api/listing-distance").addInterceptors(new HandshakeInterceptor() {
            @Override
            public boolean beforeHandshake(ServerHttpRequest request, ServerHttpResponse response,
                                           WebSocketHandler handler, Map<String, Object> attributes) {
                if (request instanceof ServletServerHttpRequest servletRequest) {
                    HttpSession session = servletRequest.getServletRequest().getSession(false);
                    if (session != null) attributes.put(HTTP_SESSION, session);
                }
                return true;
            }

            @Override
            public void afterHandshake(ServerHttpRequest request, ServerHttpResponse response,
                                       WebSocketHandler handler, Exception error) {}
        });
    }

    private Long signedInUser(WebSocketSession socket) {
        if (!(socket.getAttributes().get(HTTP_SESSION) instanceof HttpSession session)) return null;
        try {
            Object context = session.getAttribute(HttpSessionSecurityContextRepository.SPRING_SECURITY_CONTEXT_KEY);
            return context instanceof SecurityContext security ? RentalSession.userId(security.getAuthentication()) : null;
        } catch (IllegalStateException expired) {
            return null;
        }
    }
}
