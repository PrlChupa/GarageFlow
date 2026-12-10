package com.garageflow.ui.components;

import java.awt.Component;
import java.util.function.Consumer;
import java.util.function.Supplier;
import javax.swing.SwingWorker;

/** Runs database work off the event thread and delivers the result back on it. */
public final class BackgroundTask {
    private BackgroundTask() {
    }

    public static <T> void run(Component parent, Supplier<T> work, Consumer<T> onSuccess) {
        new SwingWorker<T, Void>() {
            @Override
            protected T doInBackground() {
                return work.get();
            }

            @Override
            protected void done() {
                try {
                    onSuccess.accept(get());
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                } catch (java.util.concurrent.ExecutionException e) {
                    ErrorHandler.show(parent, e);
                }
            }
        }.execute();
    }
}
