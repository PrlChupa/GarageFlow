package com.garageflow.observer;

import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.Supplier;
import java.util.logging.Level;
import java.util.logging.Logger;

/** Observable subject shared by all services. */
public class DataChangeNotifier {
    private static final Logger LOG = Logger.getLogger(DataChangeNotifier.class.getName());
    private final List<DataChangeListener> listeners = new CopyOnWriteArrayList<>();
    private int batchDepth;
    private boolean pending;

    public void addListener(DataChangeListener listener) {
        listeners.add(listener);
    }

    public void removeListener(DataChangeListener listener) {
        listeners.remove(listener);
    }

    /** A failing listener is logged and does not stop the others. Inside a batch the call is deferred. */
    public void dataChanged() {
        synchronized (this) {
            if (batchDepth > 0) {
                pending = true;
                return;
            }
        }
        fire();
    }

    /** Runs the work and notifies the listeners once at the end instead of once per change. */
    public <T> T batch(Supplier<T> work) {
        synchronized (this) {
            batchDepth++;
        }
        try {
            return work.get();
        } finally {
            boolean notify;
            synchronized (this) {
                batchDepth--;
                notify = batchDepth == 0 && pending;
                if (notify) {
                    pending = false;
                }
            }
            if (notify) {
                fire();
            }
        }
    }

    private void fire() {
        for (DataChangeListener listener : listeners) {
            try {
                listener.onDataChanged();
            } catch (RuntimeException e) {
                LOG.log(Level.WARNING, "Data change listener failed", e);
            }
        }
    }
}
