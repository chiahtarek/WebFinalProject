package com.finalweb.demo.config;

import com.finalweb.demo.entity.Coordinates;
import com.finalweb.demo.exception.ApiException;
import com.finalweb.demo.service.ListingService;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.socket.CloseStatus;
import org.springframework.web.socket.TextMessage;
import org.springframework.web.socket.WebSocketSession;
import org.springframework.web.socket.config.annotation.EnableWebSocket;
import org.springframework.web.socket.config.annotation.WebSocketConfigurer;
import org.springframework.web.socket.config.annotation.WebSocketHandlerRegistry;
import org.springframework.web.socket.handler.TextWebSocketHandler;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.ObjectMapper;

@Configuration
@EnableWebSocket
public class ListingDistanceSocketConfig implements WebSocketConfigurer {
    private record Position(Long listingId, Double latitude, Double longitude) {}
    private record Distance(Double distanceKm, String error) {}

    private final ListingService listings;
    private final ObjectMapper json;

    public ListingDistanceSocketConfig(ListingService listings, ObjectMapper json) {
        this.listings = listings;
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
                    result = new Distance(listings.distanceTo(position.listingId(), origin), null);
                } catch (JacksonException | IllegalArgumentException invalid) {
                    session.close(CloseStatus.BAD_DATA);
                    return;
                } catch (ApiException unavailable) {
                    result = new Distance(null, "Listing distance is unavailable.");
                }
                session.sendMessage(new TextMessage(json.writeValueAsString(result)));
            }
        }, "/api/listing-distance");
    }
}
