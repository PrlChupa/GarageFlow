package com.garageflow.ui.components;

import com.garageflow.exception.GarageFlowException;
import java.awt.Component;
import java.util.logging.Level;
import java.util.logging.Logger;
import javax.swing.JOptionPane;

/** Central place that turns exceptions into friendly messages. Stack traces only go to the log. */
public final class ErrorHandler {
    private static final Logger LOG = Logger.getLogger(ErrorHandler.class.getName());

    private ErrorHandler() {
    }

    /** @return text that is safe to show to the user */
    public static String userMessage(Throwable error) {
        Throwable cause = error;
        while (cause instanceof java.util.concurrent.ExecutionException && cause.getCause() != null) {
            cause = cause.getCause();
        }
        if (cause instanceof GarageFlowException) {
            return cause.getMessage();
        }
        return "Something went wrong. The problem was written to the log file (data/garageflow.log).";
    }

    /** Logs technical errors and shows a dialog. */
    public static void show(Component parent, Throwable error) {
        Throwable cause = error;
        while (cause instanceof java.util.concurrent.ExecutionException && cause.getCause() != null) {
            cause = cause.getCause();
        }
        boolean expected = cause instanceof GarageFlowException
                && !(cause instanceof com.garageflow.exception.DataAccessException);
        if (!expected) {
            LOG.log(Level.SEVERE, "Unexpected error", cause);
        }
        Notifications.error(userMessage(cause));
        JOptionPane.showMessageDialog(parent, userMessage(cause),
                expected ? "Cannot complete the action" : "Unexpected problem",
                expected ? JOptionPane.WARNING_MESSAGE : JOptionPane.ERROR_MESSAGE);
    }

    /** Asks the user to confirm a destructive action. */
    public static boolean confirm(Component parent, String message, String title) {
        return JOptionPane.showConfirmDialog(parent, message, title, JOptionPane.YES_NO_OPTION,
                JOptionPane.WARNING_MESSAGE) == JOptionPane.YES_OPTION;
    }
}
