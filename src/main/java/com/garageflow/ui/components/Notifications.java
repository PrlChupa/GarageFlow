package com.garageflow.ui.components;

import java.util.function.BiConsumer;

/** Sends success and error messages to the status bar of the main window. */
public final class Notifications {
    private static volatile BiConsumer<String, Boolean> sink = (message, error) -> { };

    private Notifications() {
    }

    public static void setSink(BiConsumer<String, Boolean> newSink) {
        sink = newSink;
    }

    public static void success(String message) {
        javax.swing.SwingUtilities.invokeLater(() -> sink.accept(message, false));
    }

    public static void error(String message) {
        javax.swing.SwingUtilities.invokeLater(() -> sink.accept(message, true));
    }
}
