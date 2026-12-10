package com.garageflow.ui.panels;

import com.garageflow.config.AppContext;
import com.garageflow.ui.components.AppButton;
import com.garageflow.ui.components.BackgroundTask;
import com.garageflow.ui.components.Column;
import com.garageflow.ui.components.EntityTable;
import com.garageflow.ui.components.ErrorHandler;
import com.garageflow.ui.components.RoundedPanel;
import com.garageflow.ui.components.Theme;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.FlowLayout;
import java.awt.Window;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.function.Supplier;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.SwingUtilities;

/**
 * A page with a filter bar, action buttons and a table. Subclasses say how to load rows and what
 * the actions do. Loading runs in a background worker.
 */
public abstract class CrudPanel<T> extends BasePage {
    private static final long serialVersionUID = 1L;
    protected final transient AppContext ctx;
    protected final EntityTable<T> table;
    private final String title;
    private final JPanel filterBar = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
    private final JPanel actionBar = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
    private final JLabel count = new JLabel(" ");
    private final transient List<AppButton> selectionButtons = new ArrayList<>();
    private String searchText = "";
    private int loadCounter;

    protected CrudPanel(AppContext ctx, String title, List<Column<T>> columns, Function<T, Color> rowColor) {
        this.ctx = ctx;
        this.title = title;
        this.table = new EntityTable<>(columns, rowColor);
        // Two rows: filters on top, actions below, so neither can overlap on narrow windows.
        filterBar.setOpaque(false);
        actionBar.setOpaque(false);
        JPanel toolbar = new JPanel(new java.awt.GridLayout(0, 1, 0, 6));
        toolbar.setOpaque(false);
        toolbar.add(filterBar);
        toolbar.add(actionBar);
        RoundedPanel card = new RoundedPanel(new BorderLayout());
        card.add(table, BorderLayout.CENTER);
        count.setFont(Theme.SMALL);
        count.setForeground(Theme.MUTED);
        count.setBorder(javax.swing.BorderFactory.createEmptyBorder(8, 2, 0, 0));
        card.add(count, BorderLayout.SOUTH);
        add(toolbar, BorderLayout.NORTH);
        add(card, BorderLayout.CENTER);
        table.onSelectionChanged(selected -> selectionButtons.forEach(b -> b.setEnabled(selected != null)));
        table.onDoubleClick(this::onOpen);
    }

    /**
     * Called on the event thread. Read the filter controls here and return the work to run in the
     * background; the work must not touch Swing components.
     */
    protected abstract Supplier<List<T>> loader(String search);

    /** Called on the event thread after new rows were shown. */
    protected void onLoaded(List<T> rows) {
    }

    /** Double click on a row. */
    protected void onOpen(T item) {
    }

    /** Adds a button that needs a selected row. */
    protected AppButton addAction(String text, AppButton.Style style, Consumer<T> action) {
        AppButton button = new AppButton(text, style);
        button.setEnabled(false);
        button.addActionListener(e -> {
            T selected = table.getSelected();
            if (selected != null) {
                runSafely(() -> action.accept(selected));
            }
        });
        selectionButtons.add(button);
        actionBar.add(button);
        return button;
    }

    /** Adds a button that works without a selection. */
    protected AppButton addGlobalAction(String text, AppButton.Style style, Runnable action) {
        AppButton button = new AppButton(text, style);
        button.addActionListener(e -> runSafely(action));
        actionBar.add(button);
        return button;
    }

    protected void addFilter(String label, JComponent component) {
        if (label != null) {
            JLabel text = new JLabel(label);
            text.setFont(Theme.SMALL);
            text.setForeground(Theme.MUTED);
            filterBar.add(text);
        }
        filterBar.add(component);
    }

    protected Window window() {
        return SwingUtilities.getWindowAncestor(this);
    }

    private void runSafely(Runnable action) {
        try {
            action.run();
        } catch (RuntimeException e) {
            ErrorHandler.show(this, e);
        }
    }

    @Override
    public String title() {
        return title;
    }

    @Override
    public boolean supportsSearch() {
        return true;
    }

    @Override
    public void search(String text) {
        searchText = text == null ? "" : text.trim();
        refresh();
    }

    @Override
    public void refresh() {
        int ticket = ++loadCounter;
        Supplier<List<T>> work;
        try {
            work = loader(searchText);
        } catch (RuntimeException e) {
            ErrorHandler.show(this, e);
            return;
        }
        BackgroundTask.run(this, work, rows -> {
            if (ticket == loadCounter) {
                table.setRows(rows);
                onLoaded(rows);
                count.setText(rows.size() + (rows.size() == 1 ? " record" : " records")
                        + (searchText.isEmpty() ? "" : " matching \"" + searchText + "\""));
            }
        });
    }
}
