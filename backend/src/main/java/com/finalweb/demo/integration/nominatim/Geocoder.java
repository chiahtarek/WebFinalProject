package com.finalweb.demo.integration.nominatim;

import com.finalweb.demo.entity.Address;
import com.finalweb.demo.entity.Coordinates;

public interface Geocoder {
    Coordinates property(Address address);
    Coordinates locality(String label);
}
