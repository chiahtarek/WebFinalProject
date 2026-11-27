package com.finalweb.demo.service;

import com.finalweb.demo.dto.*;
import com.finalweb.demo.entity.*;
import com.finalweb.demo.exception.ApiException;
import com.finalweb.demo.integration.nominatim.Geocoder;
import com.finalweb.demo.mapper.RentalMapper;
import com.finalweb.demo.repository.*;
import java.time.*;
import java.util.Locale;
import java.util.Objects;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionTemplate;

@Service
public class ListingService {
    private record AddressSnapshot(Address address, Coordinates coordinates, long version) {}

    private final PropertyRepository properties;
    private final UserRepository users;
    private final ReviewRepository reviews;
    private final Geocoder geocoder;
    private final String currency;
    private final TransactionTemplate transactions;

    public ListingService(PropertyRepository properties, UserRepository users, ReviewRepository reviews,
                          Geocoder geocoder, @Value("${app.currency:BRL}") String currency,
                          PlatformTransactionManager manager) {
        this.properties = properties;
        this.users = users;
        this.reviews = reviews;
        this.geocoder = geocoder;
        this.currency = java.util.Currency.getInstance(currency).getCurrencyCode();
        this.transactions = new TransactionTemplate(manager);
    }

    @Transactional(readOnly = true)
    public PageResult<Listings.Listing> search(Listings.Search filters, Long viewer, int page, int size) {
        if ((filters.checkIn() == null) != (filters.checkOut() == null)
                || filters.checkIn() != null && !filters.checkOut().isAfter(filters.checkIn())) {
            throw ApiException.invalid("Choose both dates, with checkout after check-in.");
        }
        if (filters.minPrice() != null && filters.maxPrice() != null
                && filters.minPrice().compareTo(filters.maxPrice()) > 0) {
            throw ApiException.invalid("Maximum price must be at least the minimum price.");
        }
        Coordinates origin = origin(viewer);
        return PageResult.from(properties.search(filter(filters.city()), filter(filters.neighborhood()),
                filters.minPrice(), filters.maxPrice(), filters.guests(), filters.checkIn(), filters.checkOut(),
                Pages.request(page, size)).map(property -> view(property, origin)));
    }

    @Transactional(readOnly = true)
    public Listings.Listing details(Long id, Long viewer) {
        return view(active(id), origin(viewer));
    }

    @Transactional(readOnly = true)
    public Double distanceTo(Long id, Coordinates origin) {
        Coordinates destination = active(id).coordinates();
        return destination == null ? null : origin.kilometersTo(destination);
    }

    @Transactional(readOnly = true)
    public PageResult<Listings.Listing> owned(Long owner, int page, int size) {
        return PageResult.from(properties.findByOwnerIdAndActiveTrue(owner, Pages.request(page, size))
                .map(property -> view(property, null)));
    }

    public Listings.Listing create(Long owner, Listings.Edit input) {
        Address address = validate(input);
        Coordinates coordinates = geocoder.property(address);
        return transactions.execute(status -> {
            Property property = new Property(users.getReferenceById(owner), currency);
            apply(property, input, address, coordinates);
            return view(properties.save(property), null);
        });
    }

    public Listings.Listing edit(Long id, Long owner, Listings.Edit input) {
        Address address = validate(input);
        AddressSnapshot before = transactions.execute(status -> {
            Property property = owned(active(id), owner);
            return new AddressSnapshot(property.address(), property.coordinates(), property.version());
        });
        Coordinates coordinates = sameLookupAddress(before.address(), address)
                ? before.coordinates() : geocoder.property(address);
        return transactions.execute(status -> {
            Property property = lockOwned(id, owner);
            if (property.version() != before.version()) {
                throw ApiException.conflict("This listing changed. Refresh it before editing again.");
            }
            apply(property, input, address, coordinates);
            return view(property, null);
        });
    }

    @Transactional
    public void archive(Long id, Long owner) { lockOwned(id, owner).archive(); }

    private Property lockOwned(Long id, Long owner) {
        return owned(properties.lockById(id).filter(Property::active)
                .orElseThrow(() -> ApiException.missing("Listing not found.")), owner);
    }

    private Property owned(Property property, Long owner) {
        if (!Objects.equals(property.ownerId(), owner)) throw ApiException.forbidden("This listing belongs to another owner.");
        return property;
    }

    private Property active(Long id) {
        return properties.findByIdAndActiveTrue(id).orElseThrow(() -> ApiException.missing("Listing not found."));
    }

    private Coordinates origin(Long viewer) {
        return viewer == null ? null : users.findById(viewer).map(User::coordinates).orElse(null);
    }

    private Listings.Listing view(Property property, Coordinates origin) {
        return RentalMapper.listing(property, origin, reviews.summarize(property.id()));
    }

    private void apply(Property property, Listings.Edit input, Address address, Coordinates coordinates) {
        property.update(input.title().strip(), input.description().strip(), input.nightlyPrice(), input.maxGuests(),
                input.timeZone().strip(), address, coordinates, input.photos());
    }

    private Address validate(Listings.Edit input) {
        if (!ZoneId.getAvailableZoneIds().contains(input.timeZone().strip())) {
            throw ApiException.invalid("Enter a valid IANA time zone, such as America/Sao_Paulo.");
        }
        Address a = input.address();
        return new Address(a.street().strip(), trimmed(a.unit()), trimmed(a.neighborhood()), a.city().strip(),
                a.region().strip(), a.postalCode().strip(), a.country().toUpperCase(Locale.ROOT));
    }

    private boolean sameLookupAddress(Address before, Address after) {
        return before.street().equalsIgnoreCase(after.street()) && before.city().equalsIgnoreCase(after.city())
                && before.region().equalsIgnoreCase(after.region()) && before.postalCode().equalsIgnoreCase(after.postalCode())
                && before.country().equalsIgnoreCase(after.country());
    }

    private String trimmed(String value) { return value == null || value.isBlank() ? null : value.strip(); }

    private String filter(String value) {
        return value == null || value.isBlank() ? null : value.strip().toLowerCase(Locale.ROOT);
    }
}
