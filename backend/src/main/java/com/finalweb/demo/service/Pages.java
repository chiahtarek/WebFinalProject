package com.finalweb.demo.service;

import com.finalweb.demo.exception.ApiException;
import org.springframework.data.domain.*;

final class Pages {
    private Pages() {}

    static Pageable request(int page, int size) {
        if (page < 0 || size < 1 || size > 50) {
            throw ApiException.invalid("Page must be non-negative and page size must be between 1 and 50.");
        }
        return PageRequest.of(page, size, Sort.by("id").descending());
    }
}
