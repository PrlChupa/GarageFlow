package com.garageflow.service;

import com.garageflow.database.DatabaseManager;
import com.garageflow.exception.EntityNotFoundException;
import com.garageflow.observer.DataChangeNotifier;
import com.garageflow.repository.CrudRepository;
import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;

/** Shared plumbing of all services: transactions, change notification and the clock. */
public abstract class AbstractService {
    protected final DatabaseManager db;
    protected final DataChangeNotifier notifier;
    protected final Clock clock;

    protected AbstractService(DatabaseManager db, DataChangeNotifier notifier, Clock clock) {
        this.db = db;
        this.notifier = notifier;
        this.clock = clock;
    }

    protected LocalDateTime now() {
        return LocalDateTime.now(clock).truncatedTo(ChronoUnit.MINUTES);
    }

    protected LocalDate today() {
        return LocalDate.now(clock);
    }

    protected static <T> T require(CrudRepository<T, Long> repository, Long id, String what) {
        if (id == null) {
            throw new EntityNotFoundException("No " + what + " selected.");
        }
        return repository.findById(id)
                .orElseThrow(() -> new EntityNotFoundException("The " + what + " no longer exists."));
    }

    protected static boolean contains(String haystack, String needle) {
        return haystack != null && haystack.toLowerCase(java.util.Locale.ROOT).contains(needle);
    }

    protected static String normalizeQuery(String text) {
        return text == null ? "" : text.trim().toLowerCase(java.util.Locale.ROOT);
    }
}
