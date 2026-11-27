package com.finalweb.demo;

import com.finalweb.demo.entity.Address;
import com.finalweb.demo.entity.Coordinates;
import com.finalweb.demo.exception.ApiException;
import com.finalweb.demo.integration.nominatim.Geocoder;
import com.finalweb.demo.security.GoogleSignIn;
import com.jayway.jsonpath.JsonPath;
import java.net.CookieManager;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.net.http.WebSocket;
import java.time.*;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.*;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.*;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.security.core.Authentication;
import org.springframework.security.oauth2.core.oidc.user.OidcUser;
import org.springframework.test.web.servlet.*;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.startsWith;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT, properties = {
        "spring.security.oauth2.client.registration.google.client-id=stayfield-test",
        "spring.security.oauth2.client.registration.google.client-secret=stayfield-test"
})
@AutoConfigureMockMvc
class DemoApplicationTests {
    private static final Instant TODAY = Instant.parse("2030-01-01T12:00:00Z");
    private static final String STAY = booking("2030-01-10", "2030-01-12", 2, 200);
    @LocalServerPort int port;
    @Autowired MockMvc api;
    @Autowired RentalClock clock;
    @Autowired TestGeocoder geocoder;
    @Autowired GoogleSignIn google;

    @BeforeEach
    void resetClock() { clock.now = TODAY; }

    @Test
    void accountSessionRequiresCsrfAndEnforcesHostAccess() throws Exception {
        api.perform(get("/api/me")).andExpect(status().isUnauthorized());
        api.perform(post("/api/auth/register").contentType("application/json")
                .content(registration("account", "CUSTOMER"))).andExpect(status().isForbidden());

        MockHttpSession guest = register("account", "CUSTOMER");
        api.perform(get("/api/me").session(guest)).andExpect(status().isOk())
                .andExpect(jsonPath("$.email").value("account@example.test"));
        api.perform(get("/api/owner/properties").session(guest)).andExpect(status().isForbidden());

        send(patch("/api/me"), guest, "{\"name\":\"Updated Guest\"}").andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("Updated Guest"));
        send(post("/api/auth/logout"), guest, null).andExpect(status().isNoContent());

        MockHttpSession login = new MockHttpSession();
        send(post("/api/auth/login"), login, "{\"email\":\"account@example.test\",\"password\":\"wrong-pass\"}")
                .andExpect(status().isUnauthorized());
        send(post("/api/auth/login"), login, "{\"email\":\"ACCOUNT@example.test\",\"password\":\"stayfield-test\"}")
                .andExpect(status().isOk()).andExpect(jsonPath("$.role").value("CUSTOMER"));
        api.perform(get("/api/me").session(login)).andExpect(status().isOk());
    }

    @Test
    void googleSignupRequiresVerifiedIdentityAndPreservesRoleOnReturningSignIn() throws Exception {
        api.perform(get("/api/status")).andExpect(jsonPath("$.googleEnabled").value(true));
        api.perform(get("/oauth2/authorization/google")).andExpect(status().is3xxRedirection())
                .andExpect(header().string("Location", startsWith("https://accounts.google.com/")));

        MockHttpSession googleSession = new MockHttpSession();
        String signup = "/api/auth/google/complete-registration";
        String role = "{\"role\":\"OWNER\"}";
        send(post(signup), googleSession, role).andExpect(status().isUnauthorized());
        completeGoogleCallback(googleSession, "google-subject", "google@example.test", false, "/login?google=unverified");
        send(post(signup), googleSession, role).andExpect(status().isUnauthorized());
        completeGoogleCallback(googleSession, "google-subject", "google@example.test", true, "/complete-registration");
        api.perform(get("/api/me").session(googleSession)).andExpect(status().isUnauthorized());
        send(post(signup), googleSession, role).andExpect(status().isCreated()).andExpect(jsonPath("$.role").value("OWNER"));

        MockHttpSession returning = new MockHttpSession();
        completeGoogleCallback(returning, "google-subject", "google@example.test", true, "/stays");
        api.perform(get("/api/me").session(returning)).andExpect(status().isOk())
                .andExpect(jsonPath("$.role").value("OWNER"));

        register("google-collision", "CUSTOMER");
        MockHttpSession collision = new MockHttpSession();
        completeGoogleCallback(collision, "different-subject", "google-collision@example.test", true, "/complete-registration");
        send(post(signup), collision, role).andExpect(status().isConflict());
        api.perform(get("/api/me").session(collision)).andExpect(status().isUnauthorized());
    }

    private void completeGoogleCallback(MockHttpSession session, String subject, String email, boolean verified,
                                        String redirect) throws Exception {
        OidcUser identity = mock(OidcUser.class);
        when(identity.getIssuer()).thenReturn(URI.create("https://accounts.google.com").toURL());
        when(identity.getSubject()).thenReturn(subject);
        when(identity.getFullName()).thenReturn("Google Guest");
        when(identity.getEmail()).thenReturn(email);
        when(identity.getEmailVerified()).thenReturn(verified);
        Authentication authentication = mock(Authentication.class);
        when(authentication.getPrincipal()).thenReturn(identity);
        var request = new MockHttpServletRequest();
        request.setSession(session);
        var response = new MockHttpServletResponse();
        google.onAuthenticationSuccess(request, response, authentication);
        assertThat(response.getRedirectedUrl()).isEqualTo(redirect);
    }

    @Test
    void listingsSearchUseSavedCoordinatesAndGeocodeOnlyAddressChanges() throws Exception {
        MockHttpSession owner = register("locator", "OWNER");
        MockHttpSession other = register("other-locator", "OWNER");
        int lookups = geocoder.calls.get();
        int id = publish(owner, "Map cabin", "Pinheiros");
        assertThat(geocoder.calls.get()).isEqualTo(lookups + 1);
        send(patch("/api/owner/properties/" + id), other, listing("Unowned edit", "Pinheiros"))
                .andExpect(status().isForbidden());
        send(patch("/api/owner/properties/" + id), owner, listing("Updated cabin", "Pinheiros"))
                .andExpect(status().isOk());
        assertThat(geocoder.calls.get()).isEqualTo(lookups + 1);

        send(put("/api/me/location"), other, "{\"label\":\"Current location\",\"latitude\":0,\"longitude\":1}")
                .andExpect(status().isOk());
        api.perform(get("/api/properties").session(other).param("city", "EXAMPLE CITY")
                        .param("neighborhood", "Pinheiros").param("guests", "2")
                        .param("maxPrice", "100").param("checkIn", "2030-01-10").param("checkOut", "2030-01-12"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.items[0].title").value("Updated cabin"))
                .andExpect(jsonPath("$.items[0].distanceKm").value(org.hamcrest.Matchers.closeTo(111.2, 0.1)));
        assertThat(geocoder.calls.get()).isEqualTo(lookups + 1);

        send(patch("/api/owner/properties/" + id), owner,
                listing("Unresolved", "Pinheiros").replace("10 Test Street", "Unresolved address"))
                .andExpect(status().isBadRequest());
        api.perform(get("/api/properties/" + id)).andExpect(status().isOk())
                .andExpect(jsonPath("$.address.street").value("10 Test Street"));
        send(patch("/api/owner/properties/" + id), owner,
                listing("Relocated cabin", "Pinheiros").replace("10 Test Street", "20 Test Street"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.address.street").value("20 Test Street"));

        send(put("/api/me/location"), other, "{\"label\":\"Example City\"}").andExpect(status().isOk());
        int afterManual = geocoder.calls.get();
        send(put("/api/me/location"), other, "{\"label\":\"Example City\"}").andExpect(status().isOk());
        assertThat(geocoder.calls.get()).isEqualTo(afterManual);
        send(delete("/api/me/location"), other, null).andExpect(status().isNoContent());
        api.perform(get("/api/me").session(other)).andExpect(jsonPath("$.location").isEmpty());
    }

    @Test
    void placeholderPhotoCanBePublishedAndSocketUpdatesDistanceAndSavedLocation() throws Exception {
        MockHttpSession owner = register("live-distance", "OWNER");
        String photo = "  test photo " + "x".repeat(2100);
        String input = listing("Live distance cabin", "Distance");
        int listingId = id(send(post("/api/owner/properties"), owner,
                input.replace("https://example.test/cabin.jpg", photo))
                .andExpect(status().isCreated()).andExpect(jsonPath("$.photos[0]").value(photo)));
        send(patch("/api/owner/properties/" + listingId), owner,
                input.replace("[\"https://example.test/cabin.jpg\"]", "[]"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.photos").isEmpty());

        BlockingQueue<String> responses = new LinkedBlockingQueue<>();
        URI endpoint = URI.create("ws://localhost:" + port + "/api/listing-distance");
        URI origin = URI.create("http://localhost:" + port);
        try (HttpClient client = HttpClient.newBuilder().cookieHandler(new CookieManager()).build()) {
            var csrfRequest = HttpRequest.newBuilder(origin.resolve("/api/auth/csrf")).build();
            var csrf = client.send(csrfRequest, HttpResponse.BodyHandlers.ofString());
            assertThat(csrf.statusCode()).isEqualTo(200);
            var loginRequest = HttpRequest.newBuilder(origin.resolve("/api/auth/login"))
                    .header("Content-Type", "application/json")
                    .header(JsonPath.read(csrf.body(), "$.header"), JsonPath.read(csrf.body(), "$.token"))
                    .POST(HttpRequest.BodyPublishers.ofString("""
                            {"email":"live-distance@example.test","password":"stayfield-test"}
                            """)).build();
            assertThat(client.send(loginRequest, HttpResponse.BodyHandlers.discarding()).statusCode()).isEqualTo(200);

            WebSocket socket = client.newWebSocketBuilder()
                    .header("Origin", origin.toString())
                    .buildAsync(endpoint, new WebSocket.Listener() {
                        private final StringBuilder response = new StringBuilder();

                        @Override
                        public CompletionStage<?> onText(WebSocket connection, CharSequence data, boolean last) {
                            response.append(data);
                            if (last) {
                                responses.add(response.toString());
                                response.setLength(0);
                            }
                            connection.request(1);
                            return null;
                        }
                    }).get(5, TimeUnit.SECONDS);
            try {
                String position = "{\"listingId\":%d,\"latitude\":0,\"longitude\":%d}";
                socket.sendText(position.formatted(listingId, 1), true).get(5, TimeUnit.SECONDS);
                assertThat(JsonPath.<Double>read(responses.poll(5, TimeUnit.SECONDS), "$.distanceKm"))
                        .isCloseTo(111.2, org.assertj.core.data.Offset.offset(0.1));
                api.perform(get("/api/me").session(owner)).andExpect(status().isOk())
                        .andExpect(jsonPath("$.location.latitude").value(0.0))
                        .andExpect(jsonPath("$.location.longitude").value(1.0));

                socket.sendText(position.formatted(listingId, 0), true).get(5, TimeUnit.SECONDS);
                assertThat(JsonPath.<Double>read(responses.poll(5, TimeUnit.SECONDS), "$.distanceKm")).isZero();
                api.perform(get("/api/me").session(owner)).andExpect(status().isOk())
                        .andExpect(jsonPath("$.location.longitude").value(0.0));
            } finally {
                socket.abort();
            }
        }
    }

    @Test
    void ownersCanBookOtherListingsAndReservationsPreservePriceAndHistory() throws Exception {
        MockHttpSession host = register("stay-host", "OWNER");
        MockHttpSession guest = register("stay-guest", "OWNER");
        int id = publish(host, "Booking cabin", "Reservations");
        String reserve = "/api/properties/" + id + "/reservations";
        send(post(reserve), host, STAY).andExpect(status().isForbidden());
        send(post(reserve), guest, booking("2030-01-10", "2030-01-12", 9, 200))
                .andExpect(status().isBadRequest());
        send(post(reserve), guest, booking("2030-01-10", "2030-01-12", 2, 199))
                .andExpect(status().isConflict()).andExpect(jsonPath("$.code").value("PRICE_CHANGED"))
                .andExpect(jsonPath("$.nightlyPrice").value(100.0));
        int stay = id(send(post(reserve), guest, STAY).andExpect(status().isCreated())
                .andExpect(jsonPath("$.total").value(200)));
        send(post(reserve), guest, STAY).andExpect(status().isConflict());
        api.perform(get("/api/properties").param("neighborhood", "Reservations")
                        .param("checkIn", "2030-01-10").param("checkOut", "2030-01-12"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.totalItems").value(0));
        int next = id(send(post(reserve), guest, booking("2030-01-12", "2030-01-13", 1, 100))
                .andExpect(status().isCreated()));
        send(post("/api/me/reservations/" + stay + "/cancel"), host, null).andExpect(status().isNotFound());
        send(post("/api/me/reservations/" + next + "/cancel"), guest, null).andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("CANCELLED"));
        send(post(reserve), guest, booking("2030-01-12", "2030-01-13", 1, 100))
                .andExpect(status().isCreated());

        send(patch("/api/owner/properties/" + id), host,
                listing("Price updated", "Reservations").replace("\"nightlyPrice\":100", "\"nightlyPrice\":150"))
                .andExpect(status().isOk());
        send(delete("/api/owner/properties/" + id), host, null).andExpect(status().isNoContent());
        api.perform(get("/api/properties/" + id)).andExpect(status().isNotFound());
        send(post(reserve), guest, STAY).andExpect(status().isNotFound());
        api.perform(get("/api/me/reservations").session(guest)).andExpect(status().isOk())
                .andExpect(jsonPath("$.items[2].total").value(200))
                .andExpect(jsonPath("$.items[2].propertyTitle").value("Booking cabin"));
        api.perform(get("/api/owner/reservations").session(host)).andExpect(status().isOk())
                .andExpect(jsonPath("$.totalItems").value(3));
        api.perform(get("/api/owner/reservations").session(guest)).andExpect(status().isOk())
                .andExpect(jsonPath("$.totalItems").value(0));
    }

    @Test
    void reviewsRequireOwnedCompletedReservationAndUpdatePublicRating() throws Exception {
        MockHttpSession host = register("review-host", "OWNER");
        MockHttpSession guest = register("review-guest", "CUSTOMER");
        int id = publish(host, "Review cabin", "Reviews");
        String reserve = "/api/properties/" + id + "/reservations";
        int stay = id(send(post(reserve), guest, STAY).andExpect(status().isCreated()));
        int cancelledStay = id(send(post(reserve), guest, booking("2030-01-12", "2030-01-13", 1, 100))
                .andExpect(status().isCreated()));
        send(post("/api/me/reservations/" + cancelledStay + "/cancel"), guest, null)
                .andExpect(status().isOk());
        String review = "/api/me/reservations/" + stay + "/review";
        String input = "{\"rating\":5,\"comment\":\"Lovely stay\"}";
        send(post(review), guest, input).andExpect(status().isConflict());
        clock.now = Instant.parse("2030-01-13T01:00:00Z");
        send(post(review), host, input).andExpect(status().isNotFound());
        send(post("/api/me/reservations/" + cancelledStay + "/review"), guest, input).andExpect(status().isConflict());
        send(post(review), guest, "{\"rating\":6}").andExpect(status().isBadRequest());
        send(post(review), guest, input).andExpect(status().isCreated());
        send(post(review), guest, input).andExpect(status().isConflict());
        api.perform(get("/api/properties/" + id)).andExpect(status().isOk())
                .andExpect(jsonPath("$.averageRating").value(5.0)).andExpect(jsonPath("$.reviewCount").value(1));
        api.perform(get("/api/properties/" + id + "/reviews")).andExpect(status().isOk())
                .andExpect(jsonPath("$.items[0].comment").value("Lovely stay"));
    }

    @Test
    void simultaneousBookingsProduceOneConfirmation() throws Exception {
        MockHttpSession host = register("race-host", "OWNER");
        MockHttpSession first = register("race-first", "CUSTOMER");
        MockHttpSession second = register("race-second", "CUSTOMER");
        String path = "/api/properties/" + publish(host, "Race cabin", "Race") + "/reservations";
        var gate = new CountDownLatch(1);
        try (var requests = Executors.newVirtualThreadPerTaskExecutor()) {
            var one = requests.submit(() -> concurrentBooking(path, first, gate));
            var two = requests.submit(() -> concurrentBooking(path, second, gate));
            gate.countDown();
            assertThat(new int[] {one.get(10, TimeUnit.SECONDS), two.get(10, TimeUnit.SECONDS)})
                    .containsExactlyInAnyOrder(201, 409);
        }
    }

    private int concurrentBooking(String path, MockHttpSession guest, CountDownLatch gate) throws Exception {
        gate.await();
        return send(post(path), guest, STAY).andReturn().getResponse().getStatus();
    }

    private MockHttpSession register(String name, String role) throws Exception {
        var session = new MockHttpSession();
        send(post("/api/auth/register"), session, registration(name, role)).andExpect(status().isCreated());
        return session;
    }

    private static String registration(String name, String role) {
        return """
            {"name":"%s","email":"%s@example.test","password":"stayfield-test","role":"%s"}
            """.formatted(name, name, role);
    }

    private int publish(MockHttpSession host, String title, String neighborhood) throws Exception {
        return id(send(post("/api/owner/properties"), host, listing(title, neighborhood)).andExpect(status().isCreated()));
    }

    private static String listing(String title, String neighborhood) {
        return """
            {"title":"%s","description":"A quiet place to stay","nightlyPrice":100,"maxGuests":4,
             "timeZone":"Etc/UTC","photos":["https://example.test/cabin.jpg"],
             "address":{"street":"10 Test Street","neighborhood":"%s","city":"Example City",
                        "region":"Example State","postalCode":"12345","country":"BR"}}
            """.formatted(title, neighborhood);
    }

    private static String booking(String checkIn, String checkOut, int guests, int total) {
        return """
            {"checkIn":"%s","checkOut":"%s","guests":%d,"expectedTotal":%d}
            """.formatted(checkIn, checkOut, guests, total);
    }

    private int id(ResultActions result) throws Exception {
        return JsonPath.read(result.andReturn().getResponse().getContentAsString(), "$.id");
    }

    private ResultActions send(MockHttpServletRequestBuilder request, MockHttpSession session, String body) throws Exception {
        String csrf = api.perform(get("/api/auth/csrf").session(session)).andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        request.session(session).header(JsonPath.<String>read(csrf, "$.header"), JsonPath.<String>read(csrf, "$.token"));
        if (body != null) request.contentType("application/json").content(body);
        return api.perform(request);
    }

    @TestConfiguration
    static class Fixtures {
        @Bean @Primary RentalClock rentalClock() { return new RentalClock(); }
        @Bean @Primary TestGeocoder testGeocoder() { return new TestGeocoder(); }
    }

    static class RentalClock extends Clock {
        volatile Instant now = TODAY;
        @Override public ZoneId getZone() { return ZoneOffset.UTC; }
        @Override public Clock withZone(ZoneId zone) { return Clock.fixed(now, zone); }
        @Override public Instant instant() { return now; }
    }

    static class TestGeocoder implements Geocoder {
        final AtomicInteger calls = new AtomicInteger();

        @Override public Coordinates property(Address address) {
            calls.incrementAndGet();
            if (address.street().startsWith("Unresolved")) throw ApiException.invalid("Address not found.");
            return new Coordinates(0, 0);
        }

        @Override public Coordinates locality(String label) {
            calls.incrementAndGet();
            return new Coordinates(0, 1);
        }
    }
}
