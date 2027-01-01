/*
 * Copyright (c) 2027 SAP SE or an SAP affiliate company. All rights reserved.
 */
package com.sap.cx.boosters.easy.core.adminapi.data;

import io.swagger.v3.oas.annotations.media.Schema;

import java.util.List;
import java.util.function.BiFunction;

/**
 * The part of a list that an answer has.
 */
@Schema(name = "EasyPagination", description = "The part of a list that an answer has")
public record PaginationData(
        @Schema(description = "The number of the page, from 0") int page,
        @Schema(description = "The most entries that a page can have") int pageSize,
        @Schema(description = "The number of all entries") int totalResults,
        @Schema(description = "The number of all pages") int totalPages) {

    /**
     * Cuts a page out of a list.
     *
     * @param all      the whole list
     * @param page     the number of the page, from 0
     * @param pageSize the most entries of the page
     * @param answer   makes the answer of the entries of the page and their position
     * @return the answer
     */
    public static <T, R> R page(final List<T> all, final int page, final int pageSize, final BiFunction<List<T>, PaginationData, R> answer) {
        // As long, because the number of the page can be very high
        final int from = (int) Math.min((long) page * pageSize, all.size());
        final int to = Math.min(from + pageSize, all.size());
        return answer.apply(all.subList(from, to), new PaginationData(page, pageSize, all.size(), (all.size() + pageSize - 1) / pageSize));
    }
}
