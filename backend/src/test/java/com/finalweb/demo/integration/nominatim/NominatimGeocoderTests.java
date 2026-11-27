package com.finalweb.demo.integration.nominatim;

import com.finalweb.demo.entity.*;
import com.finalweb.demo.exception.ApiException;
import com.finalweb.demo.repository.GeocodeCacheRepository;
import java.util.concurrent.atomic.AtomicReference;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.*;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

class NominatimGeocoderTests {
    private static final String ENDPOINT = "https://geo.example.test";
    private final RestClient.Builder builder = RestClient.builder().baseUrl(ENDPOINT);
    private final MockRestServiceServer server = MockRestServiceServer.bindTo(builder).build();
    private final GeocodeCacheRepository cache = mock(GeocodeCacheRepository.class);
    private final NominatimGeocoder geocoder = new NominatimGeocoder(cache, ENDPOINT, "Stayfield test", builder.build());

    @Test
    void encodesAddressCachesCoordinatesAndRateLimitsOtherLookups() {
        var stored = new AtomicReference<GeocodeCache>();
        when(cache.save(any(GeocodeCache.class))).thenAnswer(call -> {
            GeocodeCache cached = call.getArgument(0);
            stored.set(cached);
            return cached;
        });
        server.expect(requestTo(ENDPOINT + "/search?format=jsonv2&addressdetails=1&limit=5"
                        + "&street=Rua%20do%20Bosque%2010&city=S%C3%A3o%20Paulo&state=S%C3%A3o%20Paulo"
                        + "&postalcode=01136-000&countrycodes=br"))
                .andExpect(header("User-Agent", "Stayfield test"))
                .andRespond(withSuccess("""
                    [{"place_id":123,"lat":"-23.52","lon":"-46.65","addresstype":"house",
                      "address":{"road":"Rua do Bosque","house_number":"10","city":"São Paulo",
                                 "country_code":"br","postcode":"01136-000"}}]
                    """, MediaType.APPLICATION_JSON));
        var address = new Address("Rua do Bosque 10", "Private unit", null, "São Paulo", "São Paulo", "01136-000", "BR");
        assertThat(geocoder.property(address)).isEqualTo(new Coordinates(-23.52, -46.65));
        assertThatThrownBy(() -> geocoder.locality("Pinheiros, São Paulo")).isInstanceOf(ApiException.class)
                .hasMessageContaining("busy");
        // Subsequent reads use the cache even though a fresh outbound lookup would be rate limited.
        when(cache.findById(anyString())).thenReturn(Optional.of(stored.get()));
        assertThat(geocoder.property(address)).isEqualTo(new Coordinates(-23.52, -46.65));
        server.verify();
    }

    @Test
    void rejectsWrongHouseNumberRatherThanSavingNearbyCoordinates() {
        server.expect(requestTo(org.hamcrest.Matchers.startsWith(ENDPOINT + "/search")))
                .andRespond(withSuccess("""
                    [{"lat":"-23.52","lon":"-46.65","address":{"road":"Rua do Bosque",
                      "house_number":"12","city":"São Paulo","country_code":"br"}}]
                    """, MediaType.APPLICATION_JSON));
        var address = new Address("Rua do Bosque 10", null, null, "São Paulo", "São Paulo", "01136-000", "BR");
        assertThatThrownBy(() -> geocoder.property(address)).isInstanceOf(ApiException.class)
                .hasMessageContaining("No address match");
        verify(cache, never()).save(any(GeocodeCache.class));
        server.verify();
    }
}
