package com.garageflow.ui.components;

import java.awt.Color;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import javax.swing.BorderFactory;
import javax.swing.JLabel;
import javax.swing.JPanel;

/** Small layout helpers used by several windows. */
public final class Ui {
    private Ui() {
    }

    public static JLabel heading(String text) {
        JLabel label = new JLabel(text);
        label.setFont(Theme.HEADING);
        label.setForeground(Theme.TEXT);
        return label;
    }

    public static JLabel muted(String text) {
        JLabel label = new JLabel(text);
        label.setFont(Theme.SMALL);
        label.setForeground(Theme.MUTED);
        return label;
    }

    /** Two column grid of caption and value pairs. Values are plain text (never HTML). */
    public static JPanel infoGrid(String... captionsAndValues) {
        JPanel grid = new JPanel(new GridBagLayout());
        grid.setOpaque(false);
        for (int i = 0; i + 1 < captionsAndValues.length; i += 2) {
            GridBagConstraints c = new GridBagConstraints();
            c.gridy = i / 2;
            c.anchor = GridBagConstraints.NORTHWEST;
            c.insets = new Insets(2, 0, 2, 16);
            JLabel caption = new JLabel(captionsAndValues[i]);
            caption.setFont(Theme.BOLD);
            caption.setForeground(Theme.MUTED);
            grid.add(caption, c);
            c.gridx = 1;
            c.weightx = 1;
            c.fill = GridBagConstraints.HORIZONTAL;
            String value = captionsAndValues[i + 1];
            JLabel text = new JLabel(value == null || value.isBlank() ? "-" : value);
            text.setFont(Theme.BASE);
            grid.add(text, c);
        }
        return grid;
    }

    public static JPanel whitePanel(java.awt.LayoutManager layout, int padding) {
        JPanel panel = new JPanel(layout);
        panel.setBackground(Theme.SURFACE);
        panel.setBorder(BorderFactory.createEmptyBorder(padding, padding, padding, padding));
        return panel;
    }
}
