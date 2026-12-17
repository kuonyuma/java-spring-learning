package com.campus.barter.common;

import org.springframework.data.domain.Page;

import java.util.List;

public record PageResult<T>(
        List<T> records,
        long total,
        int page,
        int size,
        int totalPages
) {
    public static <T> PageResult<T> from(Page<T> springPage) {
        return new PageResult<>(
                springPage.getContent(),
                springPage.getTotalElements(),
                springPage.getNumber() + 1,
                springPage.getSize(),
                springPage.getTotalPages()
        );
    }

    public static <T> PageResult<T> of(List<T> records, long total, int page, int size) {
        int totalPages = size <= 0 ? 0 : (int) Math.ceil((double) total / size);
        return new PageResult<>(records, total, page, size, totalPages);
    }
}
