package com.garageflow.util;

import com.garageflow.exception.ValidationException;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.time.format.ResolverStyle;

/** Parsing and formatting of the date formats used by the application. */
public final class DateUtils {
    private static final DateTimeFormatter DATE =
            DateTimeFormatter.ofPattern("uuuu-MM-dd").withResolverStyle(ResolverStyle.STRICT);
    private static final DateTimeFormatter DATE_TIME =
            DateTimeFormatter.ofPattern("uuuu-MM-dd HH:mm").withResolverStyle(ResolverStyle.STRICT);

    private DateUtils() {
    }

    public static String format(LocalDate date) {
        return date == null ? "" : DATE.format(date);
    }

    public static String format(LocalDateTime dateTime) {
        return dateTime == null ? "" : DATE_TIME.format(dateTime);
    }

    public static LocalDate parseDate(String text, String field) {
        try {
            return LocalDate.parse(ValidationUtils.required(text, field, 10), DATE);
        } catch (DateTimeParseException e) {
            throw new ValidationException(field + " must be a real date in the form YYYY-MM-DD.");
        }
    }

    /** @return null when the text is blank */
    public static LocalDate parseOptionalDate(String text, String field) {
        return text == null || text.isBlank() ? null : parseDate(text, field);
    }

    public static LocalDateTime parseDateTime(String text, String field) {
        try {
            return LocalDateTime.parse(ValidationUtils.required(text, field, 16), DATE_TIME);
        } catch (DateTimeParseException e) {
            throw new ValidationException(field + " must be in the form YYYY-MM-DD HH:MM (24 hour).");
        }
    }

    public static void requireOrder(LocalDate from, LocalDate to) {
        if (from.isAfter(to)) {
            throw new ValidationException("The start date must not be after the end date.");
        }
    }
}
