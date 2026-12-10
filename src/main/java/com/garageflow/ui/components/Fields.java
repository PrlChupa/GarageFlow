package com.garageflow.ui.components;

import com.garageflow.exception.ValidationException;
import java.awt.Color;
import java.awt.Component;
import java.util.List;
import javax.swing.BorderFactory;
import javax.swing.DefaultListCellRenderer;
import javax.swing.JComboBox;
import javax.swing.JList;
import javax.swing.JScrollPane;
import javax.swing.JSpinner;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.SpinnerNumberModel;

/** Factory methods and readers for form input components. */
public final class Fields {
    private Fields() {
    }

    public static JTextField text(int columns) {
        JTextField field = new JTextField(columns);
        field.setFont(Theme.BASE);
        field.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(Theme.BORDER), BorderFactory.createEmptyBorder(5, 8, 5, 8)));
        return field;
    }

    public static JTextField text(String value, int columns) {
        JTextField field = text(columns);
        field.setText(value == null ? "" : value);
        return field;
    }

    public static JTextArea area(int rows, int columns) {
        JTextArea area = new JTextArea(rows, columns);
        area.setFont(Theme.BASE);
        area.setLineWrap(true);
        area.setWrapStyleWord(true);
        area.setBorder(BorderFactory.createEmptyBorder(4, 6, 4, 6));
        return area;
    }

    public static JScrollPane scroll(JTextArea area) {
        JScrollPane pane = new JScrollPane(area);
        pane.setBorder(BorderFactory.createLineBorder(Theme.BORDER));
        return pane;
    }

    public static JSpinner integer(int value, int min, int max) {
        JSpinner spinner = new JSpinner(new SpinnerNumberModel(value, min, max, 1));
        spinner.setFont(Theme.BASE);
        spinner.setEditor(new JSpinner.NumberEditor(spinner, "#0")); // no thousands separator (2026, not 2,026)
        return spinner;
    }

    /** Reads a spinner, committing text the user typed but did not confirm. */
    public static int intValue(JSpinner spinner, String field) {
        try {
            spinner.commitEdit();
        } catch (java.text.ParseException e) {
            throw new ValidationException(field + " must be a whole number.");
        }
        return ((Number) spinner.getValue()).intValue();
    }

    public static <T> JComboBox<T> combo(List<T> items) {
        JComboBox<T> combo = new JComboBox<>();
        items.forEach(combo::addItem);
        dark(combo);
        return combo;
    }

    /** Gives a combo box the flat dark look of the theme. */
    public static void dark(JComboBox<?> combo) {
        combo.setUI(new DarkComboBoxUI());
        combo.setFont(Theme.BASE);
        combo.setBackground(Theme.SURFACE);
        combo.setForeground(Theme.TEXT);
    }

    /** Combo box with an extra first entry (null) that is shown as the given text. */
    public static <T> JComboBox<T> comboWithNone(List<T> items, String noneText) {
        JComboBox<T> combo = new JComboBox<>();
        combo.addItem(null);
        items.forEach(combo::addItem);
        dark(combo);
        combo.setRenderer(new DefaultListCellRenderer() {
            private static final long serialVersionUID = 1L;

            @Override
            public Component getListCellRendererComponent(JList<?> list, Object value, int index,
                    boolean selected, boolean focus) {
                return super.getListCellRendererComponent(list, value == null ? noneText : value, index, selected, focus);
            }
        });
        return combo;
    }

    @SuppressWarnings("unchecked")
    public static <T> T selected(JComboBox<T> combo) {
        return (T) combo.getSelectedItem();
    }

    /** Selects the item with the same id (or equal value) as the given one. */
    public static <T> void select(JComboBox<T> combo, T value) {
        for (int i = 0; i < combo.getItemCount(); i++) {
            if (java.util.Objects.equals(combo.getItemAt(i), value)) {
                combo.setSelectedIndex(i);
                return;
            }
        }
    }
}
