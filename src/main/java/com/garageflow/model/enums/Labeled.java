package com.garageflow.model.enums;

/** Turns an enum constant into readable text for the UI and reports. */
public interface Labeled {
    String name();

    default String label() {
        String text = name().replace('_', ' ').toLowerCase(java.util.Locale.ROOT);
        return Character.toUpperCase(text.charAt(0)) + text.substring(1);
    }
}
