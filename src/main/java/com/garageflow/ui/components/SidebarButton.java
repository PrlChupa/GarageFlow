package com.garageflow.ui.components;

import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import javax.swing.JButton;

/** Navigation entry of the sidebar. */
public class SidebarButton extends JButton {
    private static final long serialVersionUID = 1L;
    private boolean selected;
    private boolean hover;

    public SidebarButton(String text) {
        super(text);
        setFont(Theme.BASE.deriveFont(14f));
        setForeground(Theme.SIDEBAR_TEXT);
        setHorizontalAlignment(LEFT);
        setBorderPainted(false);
        setContentAreaFilled(false);
        setFocusPainted(false);
        setOpaque(false);
        setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        setBorder(javax.swing.BorderFactory.createEmptyBorder(0, 24, 0, 8));
        setMaximumSize(new Dimension(Integer.MAX_VALUE, 42));
        setPreferredSize(new Dimension(220, 42));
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

    public void setSelectedPage(boolean value) {
        selected = value;
        setForeground(value ? java.awt.Color.WHITE : Theme.SIDEBAR_TEXT);
        setFont(value ? Theme.BOLD.deriveFont(14f) : Theme.BASE.deriveFont(14f));
        repaint();
    }

    @Override
    protected void paintComponent(Graphics g) {
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        if (selected || hover) {
            g2.setColor(Theme.SIDEBAR_HOVER);
            g2.fillRoundRect(10, 2, getWidth() - 20, getHeight() - 4, 10, 10);
        }
        if (selected) {
            g2.setColor(Theme.ACCENT);
            g2.fillRoundRect(10, 8, 4, getHeight() - 16, 4, 4);
        }
        g2.dispose();
        super.paintComponent(g);
    }
}
