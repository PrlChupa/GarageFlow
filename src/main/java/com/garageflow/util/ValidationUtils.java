package com.garageflow.util;

import com.garageflow.exception.ValidationException;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Locale;
import java.util.regex.Pattern;

/** Central input validation. Every method returns the cleaned value or throws ValidationException. */
public final class ValidationUtils {
    private static final Pattern EMAIL = Pattern.compile("[A-Za-z0-9._%+-]+@[A-Za-z0-9-]+(\\.[A-Za-z0-9-]+)*\\.[A-Za-z]{2,}");
    private static final Pattern PHONE = Pattern.compile("\\+?[0-9 ()-]+");
    private static final Pattern VIN = Pattern.compile("[A-HJ-NPR-Z0-9]{17}");
    private static final Pattern PLATE = Pattern.compile("[A-Z0-9][A-Z0-9 -]{1,10}[A-Z0-9]");
    private static final BigDecimal MAX_MONEY = new BigDecimal("999999999.99");

    private ValidationUtils() {
    }

    public static String required(String value, String field, int maxLength) {
        if (value == null || value.isBlank()) {
            throw new ValidationException(field + " is required.");
        }
        return limit(value.trim(), field, maxLength);
    }

    /** @return the trimmed text, or null when blank */
    public static String optional(String value, String field, int maxLength) {
        return value == null || value.isBlank() ? null : limit(value.trim(), field, maxLength);
    }

    private static String limit(String value, String field, int maxLength) {
        if (value.length() > maxLength) {
            throw new ValidationException(field + " must be at most " + maxLength + " characters.");
        }
        return value;
    }

    public static <T> T selected(T value, String field) {
        if (value == null) {
            throw new ValidationException("Please select " + field + ".");
        }
        return value;
    }

    public static String phone(String value) {
        String phone = required(value, "Phone number", 25);
        long digits = phone.chars().filter(Character::isDigit).count();
        if (!PHONE.matcher(phone).matches() || digits < 7 || digits > 15) {
            throw new ValidationException("Phone number must contain 7-15 digits, for example +1 555 010 2030.");
        }
        return phone;
    }

    public static String email(String value) {
        String email = optional(value, "Email", 100);
        if (email != null && !EMAIL.matcher(email).matches()) {
            throw new ValidationException("Email address is not valid.");
        }
        return email;
    }

    public static String vin(String value) {
        String vin = required(value, "VIN", 17).toUpperCase(Locale.ROOT);
        if (!VIN.matcher(vin).matches()) {
            throw new ValidationException("VIN must be exactly 17 letters and digits, without I, O or Q.");
        }
        return vin;
    }

    public static String licensePlate(String value) {
        String plate = required(value, "License plate", 12).toUpperCase(Locale.ROOT).replaceAll("\\s+", " ");
        if (!PLATE.matcher(plate).matches()) {
            throw new ValidationException("License plate must be 3-12 letters, digits, spaces or dashes.");
        }
        return plate;
    }

    public static int range(int value, int min, int max, String field) {
        if (value < min || value > max) {
            throw new ValidationException(field + " must be between " + min + " and " + max + ".");
        }
        return value;
    }

    /** Money must be zero or more, with at most two decimals. */
    public static BigDecimal money(BigDecimal value, String field) {
        if (value == null) {
            throw new ValidationException(field + " is required.");
        }
        if (value.signum() < 0 || value.compareTo(MAX_MONEY) > 0) {
            throw new ValidationException(field + " must be between 0 and " + MAX_MONEY + ".");
        }
        if (value.stripTrailingZeros().scale() > 2) {
            throw new ValidationException(field + " can have at most two decimal places.");
        }
        return value.setScale(2, RoundingMode.UNNECESSARY);
    }

    public static BigDecimal parseMoney(String text, String field) {
        try {
            return money(new BigDecimal(required(text, field, 20).replace(",", "")), field);
        } catch (NumberFormatException e) {
            throw new ValidationException(field + " must be a number such as 49.90.");
        }
    }

    public static int parseInt(String text, String field) {
        try {
            return Integer.parseInt(required(text, field, 11));
        } catch (NumberFormatException e) {
            throw new ValidationException(field + " must be a whole number.");
        }
    }
}
