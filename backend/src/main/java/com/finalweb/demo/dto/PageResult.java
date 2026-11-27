package com.finalweb.demo.dto;

import java.util.List;
import org.springframework.data.domain.Page;

public record PageResult<T>(List<T> items, int page, int totalPages, long totalItems) {
    public static <T> PageResult<T> from(Page<T> page) {
        return new PageResult<>(page.getContent(), page.getNumber(), page.getTotalPages(), page.getTotalElements());
    }
}
