package com.garageflow.ui.panels;

import com.garageflow.ui.components.Theme;
import javax.swing.JPanel;
import javax.swing.border.EmptyBorder;
import java.awt.BorderLayout;

/** A page shown in the main area of the window. */
public abstract class BasePage extends JPanel {
    private static final long serialVersionUID = 1L;

    protected BasePage() {
        super(new BorderLayout(0, 12));
        setBackground(Theme.BACKGROUND);
        setBorder(new EmptyBorder(16, 20, 16, 20));
    }

    /** @return the title shown in the top bar */
    public abstract String title();

    /** Reloads the data of the page. Safe to call often; the work happens in the background. */
    public abstract void refresh();

    /** @return whether the top bar search field filters this page */
    public boolean supportsSearch() {
        return false;
    }

    public void search(String text) {
    }
}
