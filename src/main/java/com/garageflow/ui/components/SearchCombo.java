package com.garageflow.ui.components;

import java.awt.event.KeyAdapter;
import java.awt.event.KeyEvent;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import javax.swing.BorderFactory;
import javax.swing.DefaultComboBoxModel;
import javax.swing.JComboBox;
import javax.swing.JTextField;

/**
 * Editable drop-down with search: while the user types, the list shows only the matching items.
 * Any text may also be typed freely. Read the text with {@link #value()}.
 */
public class SearchCombo extends JComboBox<String> {
    private static final long serialVersionUID = 1L;
    private final transient List<String> all = new ArrayList<>();
    private final JTextField editorField;

    public SearchCombo(List<String> items) {
        setEditable(true);
        Fields.dark(this);
        setMaximumRowCount(10);
        editorField = (JTextField) getEditor().getEditorComponent();
        editorField.setFont(Theme.BASE);
        editorField.setBackground(Theme.SURFACE);
        editorField.setForeground(Theme.TEXT);
        editorField.setCaretColor(Theme.TEXT);
        editorField.setBorder(BorderFactory.createEmptyBorder(4, 8, 4, 8));
        all.addAll(items);
        fill("");
        editorField.addKeyListener(new KeyAdapter() {
            @Override
            public void keyReleased(KeyEvent e) {
                switch (e.getKeyCode()) {
                    case KeyEvent.VK_UP, KeyEvent.VK_DOWN, KeyEvent.VK_ENTER, KeyEvent.VK_ESCAPE,
                            KeyEvent.VK_LEFT, KeyEvent.VK_RIGHT, KeyEvent.VK_TAB, KeyEvent.VK_SHIFT -> {
                        return;
                    }
                    default -> filter();
                }
            }
        });
    }

    /** @return the text in the field, trimmed (empty string when nothing was entered) */
    public String value() {
        String text = editorField.getText();
        return text == null ? "" : text.trim();
    }

    public void setValue(String text) {
        setSelectedItem(text == null ? "" : text);
        editorField.setText(text == null ? "" : text);
    }

    /** Replaces the suggestions and keeps the text already in the field. */
    public void setItems(List<String> items) {
        String text = editorField.getText();
        all.clear();
        all.addAll(items);
        fill("");
        setValue(text);
    }

    /** Shows only the items that contain the typed text. */
    private void filter() {
        String text = editorField.getText();
        int caret = editorField.getCaretPosition();
        fill(text);
        editorField.setText(text);
        editorField.setCaretPosition(Math.min(caret, text.length()));
        if (getItemCount() > 0 && editorField.isShowing()) {
            setPopupVisible(false);
            setPopupVisible(true);
        } else {
            setPopupVisible(false);
        }
    }

    private void fill(String text) {
        String query = text == null ? "" : text.trim().toLowerCase(Locale.ROOT);
        List<String> matches = new ArrayList<>();
        for (String item : all) {
            if (query.isEmpty() || item.toLowerCase(Locale.ROOT).contains(query)) {
                matches.add(item);
            }
        }
        DefaultComboBoxModel<String> model = new DefaultComboBoxModel<>(matches.toArray(new String[0]));
        model.setSelectedItem(text);
        setModel(model);
    }
}
