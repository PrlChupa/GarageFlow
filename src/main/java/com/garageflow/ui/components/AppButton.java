package com.garageflow.ui.components;

import java.awt.Color;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import javax.swing.JButton;

/** A flat rounded button in one of three styles. */
public class AppButton extends JButton {
    private static final long serialVersionUID = 1L;

    /** Visual style of a button. */
    public enum Style { PRIMARY, SECONDARY, DANGER }

    private final Style style;
    private boolean hover;

    public AppButton(String text, Style style) {
        super(text);
        this.style = style;
        setFont(Theme.BOLD);
        setFocusPainted(false);
        setBorderPainted(false);
        setContentAreaFilled(false);
        setOpaque(false);
        setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        setForeground(style == Style.SECONDARY ? Theme.TEXT : Color.WHITE);
        addMouseListener(new MouseAdapter() {
            @Override
            public void mouseEntered(MouseEvent e) {
                hover = true;
                repaint();
            }

            @Override
            public void mouseExited(MouseEvent e) {
                hover = false;
                repaint();
            }
        });
    }

    public AppButton(String text) {
        this(text, Style.SECONDARY);
    }

    @Override
    public Dimension getPreferredSize() {
        FontMetrics metrics = getFontMetrics(getFont());
        return new Dimension(metrics.stringWidth(getText()) + 32, 34);
    }

    @Override
    protected void paintComponent(Graphics g) {
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        Color fill = switch (style) {
            case PRIMARY -> hover ? Theme.ACCENT_DARK : Theme.ACCENT;
            case DANGER -> hover ? Theme.DANGER.darker() : Theme.DANGER;
            case SECONDARY -> hover ? Theme.BUTTON_HOVER : Theme.SURFACE;
        };
        if (!isEnabled()) {
            fill = Theme.DISABLED;
        }
        g2.setColor(fill);
        g2.fillRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 12, 12);
        if (style == Style.SECONDARY) {
            g2.setColor(Theme.BORDER);
            g2.drawRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 12, 12);
        }
        g2.setColor(isEnabled() ? getForeground() : Theme.MUTED);
        g2.setFont(getFont());
        FontMetrics metrics = g2.getFontMetrics();
        int x = (getWidth() - metrics.stringWidth(getText())) / 2;
        int y = (getHeight() - metrics.getHeight()) / 2 + metrics.getAscent();
        g2.drawString(getText(), x, y);
        g2.dispose();
    }
}
