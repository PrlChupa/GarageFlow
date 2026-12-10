package com.garageflow.repository;

import java.util.List;
import java.util.Optional;

/** Basic persistence operations for one entity type. */
public interface CrudRepository<T, ID> {
    /** Inserts a new entity or updates an existing one. */
    T save(T entity);

    Optional<T> findById(ID id);

    List<T> findAll();

    void deleteById(ID id);

    long count();
}
