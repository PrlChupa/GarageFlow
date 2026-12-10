package com.garageflow.ui.components;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import javax.swing.BorderFactory;
import javax.swing.JLabel;
import javax.swing.JPanel;

/** A dashboard tile with a title, a big number and a coloured accent strip. */
public class StatCard extends RoundedPanel {
    private static final long serialVersionUID = 1L;
    private final JLabel value = new JLabel("-");
    private final JLabel note = new JLabel(" ");

    public StatCard(String title, Color accent) {
        super(new BorderLayout(0, 4));
        JPanel strip = new JPanel();
        strip.setBackground(accent);
        strip.setPreferredSize(new Dimension(4, 10));
        JLabel heading = new JLabel(title.toUpperCase(java.util.Locale.ROOT));
        heading.setFont(Theme.SMALL.deriveFont(java.awt.Font.BOLD, 11f));
        heading.setForeground(Theme.MUTED);
        value.setFont(Theme.BIG_NUMBER);
        value.setForeground(Theme.TEXT);
        note.setFont(Theme.SMALL);
        note.setForeground(Theme.MUTED);
        JPanel text = new JPanel(new BorderLayout(0, 2));
        text.setOpaque(false);
        text.add(heading, BorderLayout.NORTH);
        text.add(value, BorderLayout.CENTER);
        text.add(note, BorderLayout.SOUTH);
        add(strip, BorderLayout.WEST);
        add(text, BorderLayout.CENTER);
        strip.setBorder(BorderFactory.createEmptyBorder());
        setBorder(BorderFactory.createEmptyBorder(12, 12, 12, 14));
        text.setBorder(BorderFactory.createEmptyBorder(0, 12, 0, 0));
    }

    public void set(String newValue, String newNote) {
        value.setText(newValue);
        note.setText(newNote == null || newNote.isEmpty() ? " " : newNote);
    }
}
