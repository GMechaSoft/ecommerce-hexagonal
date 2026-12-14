package com.ecommerce.application.reporting;

import java.util.List;
import java.util.function.BiFunction;
import java.util.stream.IntStream;

/** Numbers the rows of a top from 1, in the order the read port returned them. */
final class Ranking {

    /** Both tops show the first five, as the statement asks. */
    static final int TOP_SIZE = 5;

    private Ranking() {
    }

    static <T, R> List<R> rank(List<T> rows, BiFunction<Integer, T, R> toResult) {
        return IntStream.range(0, rows.size()).mapToObj(i -> toResult.apply(i + 1, rows.get(i))).toList();
    }
}
