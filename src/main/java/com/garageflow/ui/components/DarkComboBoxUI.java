package com.garageflow.ui.components;

import java.awt.Dimension;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Rectangle;
import java.awt.RenderingHints;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.plaf.basic.BasicComboBoxUI;

/** Flat combo box matching the dark theme (Nimbus draws light grey gradients that look wrong on dark panels). */
final class DarkComboBoxUI extends BasicComboBoxUI {
    @Override
    protected void installDefaults() {
        super.installDefaults();
        comboBox.setBackground(Theme.SURFACE);
        comboBox.setForeground(Theme.TEXT);
        comboBox.setBorder(BorderFactory.createLineBorder(Theme.BORDER));
        comboBox.setOpaque(true);
    }

    @Override
    protected JButton createArrowButton() {
        JButton button = new JButton() {
            private static final long serialVersionUID = 1L;

            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(Theme.SURFACE);
                g2.fillRect(0, 0, getWidth(), getHeight());
                g2.setColor(comboBox.isEnabled() ? Theme.MUTED : Theme.INACTIVE_TEXT);
                int cx = getWidth() / 2;
                int cy = getHeight() / 2;
                g2.fillPolygon(new int[] {cx - 4, cx + 4, cx}, new int[] {cy - 2, cy - 2, cy + 3}, 3);
                g2.dispose();
            }

            @Override
            public Dimension getPreferredSize() {
                return new Dimension(22, 22);
            }
        };
        button.setBorder(BorderFactory.createEmptyBorder());
        button.setFocusable(false);
        button.setContentAreaFilled(false);
        return button;
    }

    @Override
    public void paintCurrentValueBackground(Graphics g, Rectangle bounds, boolean hasFocus) {
        g.setColor(hasFocus ? Theme.SELECTION : Theme.SURFACE);
        g.fillRect(bounds.x, bounds.y, bounds.width, bounds.height);
    }

    @Override
    public void paint(Graphics g, JComponent c) {
        super.paint(g, c);
    }
}
