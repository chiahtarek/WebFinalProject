package com.finalweb.demo.integration.nominatim;

import com.finalweb.demo.entity.*;
import com.finalweb.demo.exception.ApiException;
import com.finalweb.demo.repository.GeocodeCacheRepository;
import java.net.http.HttpClient;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.Duration;
import java.text.Normalizer;
import java.util.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.HttpStatus;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

@Component
public class NominatimGeocoder implements Geocoder {
    private static final Set<String> LOCALITIES = Set.of(
            "city", "town", "village", "municipality", "hamlet", "suburb", "quarter", "neighbourhood",
            "city_district", "borough", "locality");

    private final GeocodeCacheRepository cache;
    private final RestClient client;
    private final String endpoint;
    private final String userAgent;
    private final Object requestLock = new Object();
    private long nextRequest;
    private boolean requested;

    @Autowired
    public NominatimGeocoder(GeocodeCacheRepository cache, @Value("${app.geocoding.url:}") String endpoint,
                             @Value("${app.geocoding.user-agent:}") String userAgent) {
        this(cache, endpoint, userAgent, createClient(endpoint));
    }

    NominatimGeocoder(GeocodeCacheRepository cache, String endpoint, String userAgent, RestClient client) {
        this.cache = cache;
        this.endpoint = endpoint;
        this.userAgent = userAgent;
        this.client = client;
    }

    private static RestClient createClient(String endpoint) {
        var factory = new JdkClientHttpRequestFactory(HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(4)).build());
        factory.setReadTimeout(Duration.ofSeconds(6));
        return RestClient.builder().baseUrl(endpoint).requestFactory(factory).build();
    }

    @Override
    public Coordinates property(Address address) {
        Map<String, String> fields = new LinkedHashMap<>();
        fields.put("street", address.street());
        fields.put("city", address.city());
        fields.put("state", address.region());
        fields.put("postalcode", address.postalCode());
        fields.put("countrycodes", address.country().toLowerCase(Locale.ROOT));
        return lookup(fields, true);
    }

    @Override
    public Coordinates locality(String label) {
        return lookup(Map.of("q", label), false);
    }

    private Coordinates lookup(Map<String, String> fields, boolean property) {
        String key = key(endpoint + fields);
        synchronized (requestLock) {
            var cached = cache.findById(key);
            if (cached.isPresent()) return cached.get().coordinates();
            if (endpoint.isBlank() || userAgent.isBlank()) {
                throw unavailable("Address lookup is not configured. Contact the site administrator.");
            }
            if (requested && System.nanoTime() - nextRequest < 0) {
                throw unavailable("Address lookup is busy. Wait a moment and try again.");
            }
            requested = true;
            nextRequest = System.nanoTime() + Duration.ofSeconds(1).toNanos();
            try {
                List<Result> results = client.get()
                        .uri(builder -> {
                            builder.pathSegment("search").queryParam("format", "jsonv2")
                                    .queryParam("addressdetails", 1).queryParam("limit", 5);
                            fields.forEach((name, value) -> builder.queryParam(name, "{" + name + "}"));
                            return builder.build(fields);
                        })
                        .header("User-Agent", userAgent)
                        .retrieve()
                        .body(new ParameterizedTypeReference<List<Result>>() {});
                List<Result> matches = results == null ? List.of() : results.stream()
                        .filter(result -> matches(result, fields, property))
                        .toList();
                if (matches.isEmpty()) {
                    throw ApiException.invalid("No address match found. Check the street number, city, postal code, and country.");
                }
                Coordinates coordinates = matches.getFirst().coordinates();
                if (matches.stream().anyMatch(result -> coordinates.kilometersTo(result.coordinates()) > 0.25)) {
                    throw ApiException.invalid("Several locations match. Add more address detail.");
                }
                cache.save(new GeocodeCache(key, coordinates));
                return coordinates;
            } catch (RestClientException | IllegalArgumentException error) {
                throw unavailable("Address lookup is temporarily unavailable. Try again shortly.");
            }
        }
    }

    private boolean matches(Result result, Map<String, String> fields, boolean property) {
        if (!property) return result.addresstype() != null && LOCALITIES.contains(result.addresstype());
        Map<String, String> parts = result.address();
        if (parts == null || !fields.get("countrycodes").equalsIgnoreCase(parts.get("country_code"))) return false;
        boolean locality = List.of("city", "town", "village", "municipality", "hamlet").stream()
                .map(parts::get).filter(Objects::nonNull)
                .anyMatch(name -> normalize(fields.get("city")).equals(normalize(name)));
        String houseNumber = parts.get("house_number");
        String road = parts.get("road");
        if (!locality || houseNumber == null || road == null) return false;
        String inputStreet = normalize(fields.get("street"));
        boolean street = inputStreet.equals(normalize(road + " " + houseNumber))
                || inputStreet.equals(normalize(houseNumber + " " + road));
        String postalCode = parts.get("postcode");
        return street && (postalCode == null || compactPostal(fields.get("postalcode")).equals(compactPostal(postalCode)));
    }

    private String normalize(String input) {
        return Normalizer.normalize(input.toLowerCase(Locale.ROOT), Normalizer.Form.NFD)
                .replaceAll("\\p{M}", "").replaceAll("[^\\p{L}\\p{N}]+", " ").strip();
    }

    private String compactPostal(String input) { return normalize(input).replace(" ", ""); }

    private String key(String query) {
        try {
            return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256")
                    .digest(query.toLowerCase(Locale.ROOT).getBytes(StandardCharsets.UTF_8)));
        } catch (NoSuchAlgorithmException error) {
            throw new IllegalStateException(error);
        }
    }

    private ApiException unavailable(String message) {
        return new ApiException(HttpStatus.SERVICE_UNAVAILABLE, message);
    }

    public record Result(String lat, String lon, String addresstype, Map<String, String> address) {
        Coordinates coordinates() {
            if (lat == null || lon == null) throw new IllegalArgumentException("Missing geocode");
            return new Coordinates(Double.parseDouble(lat), Double.parseDouble(lon));
        }
    }
}
