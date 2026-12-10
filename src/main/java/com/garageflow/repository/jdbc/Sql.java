package com.garageflow.repository.jdbc;

import com.garageflow.util.CurrencyUtils;
import java.math.BigDecimal;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.LocalDateTime;

/** Conversion between Java types and the column formats used in SQLite. */
final class Sql {
    private Sql() {
    }

    static void bind(PreparedStatement statement, Object... values) throws SQLException {
        for (int i = 0; i < values.length; i++) {
            Object value = values[i];
            if (value instanceof BigDecimal money) {
                value = CurrencyUtils.toCents(money);
            } else if (value instanceof Boolean flag) {
                value = flag ? 1 : 0;
            } else if (value instanceof Enum<?> constant) {
                value = constant.name();
            } else if (value instanceof LocalDate || value instanceof LocalDateTime) {
                value = value.toString();
            }
            statement.setObject(i + 1, value);
        }
    }

    static BigDecimal money(ResultSet rs, String column) throws SQLException {
        long cents = rs.getLong(column);
        return rs.wasNull() ? null : CurrencyUtils.fromCents(cents);
    }

    static Long nullableLong(ResultSet rs, String column) throws SQLException {
        long value = rs.getLong(column);
        return rs.wasNull() ? null : value;
    }

    static LocalDate date(ResultSet rs, String column) throws SQLException {
        String text = rs.getString(column);
        return text == null ? null : LocalDate.parse(text);
    }

    static LocalDateTime dateTime(ResultSet rs, String column) throws SQLException {
        String text = rs.getString(column);
        return text == null ? null : LocalDateTime.parse(text);
    }
}
