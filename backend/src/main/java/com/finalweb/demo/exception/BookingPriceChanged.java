package com.finalweb.demo.exception;

import java.math.BigDecimal;
import org.springframework.http.HttpStatus;

public class BookingPriceChanged extends ApiException {
    private final BigDecimal nightlyPrice;

    public BookingPriceChanged(BigDecimal nightlyPrice) {
        super(HttpStatus.CONFLICT, "The nightly price changed. Review the updated total before confirming.");
        this.nightlyPrice = nightlyPrice;
    }

    public BigDecimal nightlyPrice() { return nightlyPrice; }
}
