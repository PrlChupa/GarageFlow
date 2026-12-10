package com.garageflow.observer;

/** Observer notified after stored data has changed. */
@FunctionalInterface
public interface DataChangeListener {
    void onDataChanged();
}
