package com.garageflow.ui.components;

import java.awt.BorderLayout;
import javax.swing.JComponent;
import javax.swing.JPanel;

/** Puts a small button to the right of a field, e.g. "Random". */
public final class RandomButton {
    private RandomButton() {
    }

    public static JPanel beside(JComponent field, String text, Runnable action) {
        JPanel panel = new JPanel(new BorderLayout(6, 0));
        panel.setOpaque(false);
        AppButton button = new AppButton(text);
        button.addActionListener(e -> action.run());
        panel.add(field, BorderLayout.CENTER);
        panel.add(button, BorderLayout.EAST);
        return panel;
    }
}
