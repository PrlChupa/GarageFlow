package com.garageflow.service;

import com.garageflow.database.DatabaseManager;
import com.garageflow.exception.ValidationException;
import com.garageflow.model.ServiceItem;
import com.garageflow.observer.DataChangeNotifier;
import com.garageflow.repository.CrudRepository;
import com.garageflow.util.ValidationUtils;
import java.time.Clock;
import java.util.List;

/** The catalog of services the workshop offers. Services are deactivated, not deleted. */
public class ServiceCatalogService extends AbstractService {
    private final CrudRepository<ServiceItem, Long> services;

    public ServiceCatalogService(DatabaseManager db, DataChangeNotifier notifier, Clock clock,
            CrudRepository<ServiceItem, Long> services) {
        super(db, notifier, clock);
        this.services = services;
    }

    public static void validate(ServiceItem item) {
        item.setName(ValidationUtils.required(item.getName(), "Service name", 100));
        item.setDescription(ValidationUtils.optional(item.getDescription(), "Description", 300));
        item.setPrice(ValidationUtils.money(item.getPrice(), "Standard price"));
        ValidationUtils.range(item.getDurationMinutes(), 5, 1440, "Estimated duration (minutes)");
    }

    public ServiceItem save(ServiceItem item) {
        validate(item);
        boolean duplicate = services.findAll().stream()
                .anyMatch(other -> other.getName().equalsIgnoreCase(item.getName())
                        && !other.getId().equals(item.getId()));
        if (duplicate) {
            throw new ValidationException("A service named \"" + item.getName() + "\" already exists.");
        }
        services.save(item);
        notifier.dataChanged();
        return item;
    }

    public void setActive(long id, boolean active) {
        ServiceItem item = require(services, id, "service");
        item.setActive(active);
        services.save(item);
        notifier.dataChanged();
    }

    public ServiceItem get(Long id) {
        return require(services, id, "service");
    }

    public List<ServiceItem> findAll() {
        return services.findAll();
    }

    public List<ServiceItem> findActive() {
        return services.findAll().stream().filter(ServiceItem::isActive).toList();
    }

    public List<ServiceItem> search(String text) {
        String query = normalizeQuery(text);
        return services.findAll().stream()
                .filter(s -> query.isEmpty() || contains(s.getName(), query) || contains(s.getDescription(), query))
                .toList();
    }
}
