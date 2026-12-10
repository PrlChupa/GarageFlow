package com.garageflow.repository.jdbc;

import com.garageflow.database.DatabaseManager;
import com.garageflow.exception.EntityNotFoundException;
import com.garageflow.model.BaseEntity;
import com.garageflow.repository.CrudRepository;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Optional;

/**
 * Template for JDBC repositories. Subclasses supply the column list, the values to write and the
 * row mapping. Table and column names are compile time constants; all data goes through parameters.
 */
public abstract class AbstractJdbcRepository<T extends BaseEntity> implements CrudRepository<T, Long> {
    protected final DatabaseManager db;
    private final String table;
    private final List<String> columns;

    protected AbstractJdbcRepository(DatabaseManager db, String table, String... columns) {
        this.db = db;
        this.table = table;
        this.columns = List.of(columns);
    }

    /** @return values in the same order as the columns */
    protected abstract Object[] values(T entity);

    protected abstract T map(ResultSet rs) throws SQLException;

    /** Override to join display names; the main table must be aliased t. */
    protected String selectSql() {
        return "SELECT t.* FROM " + table + " t";
    }

    protected String orderBy() {
        return "t.id";
    }

    @Override
    public T save(T entity) {
        if (entity.isNew()) {
            insert(entity);
        } else {
            update(entity);
        }
        return entity;
    }

    private void insert(T entity) {
        String sql = "INSERT INTO " + table + " (" + String.join(", ", columns) + ") VALUES ("
                + String.join(", ", Collections.nCopies(columns.size(), "?")) + ")";
        long id = db.execute(connection -> {
            try (PreparedStatement statement = connection.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
                Sql.bind(statement, values(entity));
                statement.executeUpdate();
                try (ResultSet keys = statement.getGeneratedKeys()) {
                    if (!keys.next()) {
                        throw new SQLException("No id was generated");
                    }
                    return keys.getLong(1);
                }
            }
        });
        entity.setId(id);
    }

    private void update(T entity) {
        String sql = "UPDATE " + table + " SET " + String.join(" = ?, ", columns) + " = ? WHERE id = ?";
        List<Object> parameters = new ArrayList<>(java.util.Arrays.asList(values(entity)));
        parameters.add(entity.getId());
        if (executeUpdate(sql, parameters.toArray()) == 0) {
            throw new EntityNotFoundException("The record no longer exists. Refresh and try again.");
        }
    }

    @Override
    public Optional<T> findById(Long id) {
        return query("t.id = ?", id).stream().findFirst();
    }

    @Override
    public List<T> findAll() {
        return query(null);
    }

    protected List<T> query(String where, Object... parameters) {
        String sql = selectSql() + (where == null ? "" : " WHERE " + where) + " ORDER BY " + orderBy();
        return db.execute(connection -> {
            try (PreparedStatement statement = connection.prepareStatement(sql)) {
                Sql.bind(statement, parameters);
                try (ResultSet rs = statement.executeQuery()) {
                    List<T> result = new ArrayList<>();
                    while (rs.next()) {
                        T entity = map(rs);
                        entity.setId(rs.getLong("id"));
                        result.add(entity);
                    }
                    return result;
                }
            }
        });
    }

    protected int executeUpdate(String sql, Object... parameters) {
        return db.execute(connection -> {
            try (PreparedStatement statement = connection.prepareStatement(sql)) {
                Sql.bind(statement, parameters);
                return statement.executeUpdate();
            }
        });
    }

    @Override
    public void deleteById(Long id) {
        if (executeUpdate("DELETE FROM " + table + " WHERE id = ?", id) == 0) {
            throw new EntityNotFoundException("The record no longer exists.");
        }
    }

    @Override
    public long count() {
        return db.execute(connection -> {
            try (PreparedStatement statement = connection.prepareStatement("SELECT COUNT(*) FROM " + table);
                    ResultSet rs = statement.executeQuery()) {
                rs.next();
                return rs.getLong(1);
            }
        });
    }
}
