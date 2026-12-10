package com.garageflow.ui.components;

import java.util.function.Function;

/** Definition of one table column: title, value type (used for sorting) and value getter. */
public record Column<T>(String title, Class<?> type, Function<T, Object> getter) {
    public static <T> Column<T> of(String title, Class<?> type, Function<T, Object> getter) {
        return new Column<>(title, type, getter);
    }

    public static <T> Column<T> text(String title, Function<T, Object> getter) {
        return new Column<>(title, String.class, getter);
    }
}
