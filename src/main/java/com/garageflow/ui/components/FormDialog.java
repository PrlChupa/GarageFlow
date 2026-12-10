package com.garageflow.ui.components;

import com.garageflow.exception.GarageFlowException;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.FlowLayout;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.awt.Window;
import javax.swing.BorderFactory;
import javax.swing.JComponent;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.KeyStroke;

/**
 * Base class of input dialogs. Subclasses add rows in their constructor and implement
 * {@link #save()}. Validation errors from the services are shown inside the dialog, which stays open.
 */
public abstract class FormDialog extends JDialog {
    private static final long serialVersionUID = 1L;
    private final JPanel form = new JPanel(new GridBagLayout());
    private final JLabel error = new JLabel(" ");
    private final AppButton saveButton;
    private int row;
    private boolean saved;

    protected FormDialog(Window owner, String title, String saveText) {
        super(owner, title, ModalityType.APPLICATION_MODAL);
        setDefaultCloseOperation(DISPOSE_ON_CLOSE);
        JPanel content = new JPanel(new BorderLayout(0, 8));
        content.setBorder(BorderFactory.createEmptyBorder(16, 20, 14, 20));
        content.setBackground(Theme.SURFACE);
        form.setOpaque(false);
        error.setForeground(Theme.DANGER);
        error.setFont(Theme.BASE);
        saveButton = new AppButton(saveText, AppButton.Style.PRIMARY);
        AppButton cancel = new AppButton("Cancel");
        saveButton.addActionListener(e -> trySave());
        cancel.addActionListener(e -> dispose());
        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        buttons.setOpaque(false);
        buttons.add(cancel);
        buttons.add(saveButton);
        JPanel south = new JPanel(new BorderLayout(0, 8));
        south.setOpaque(false);
        south.add(error, BorderLayout.NORTH);
        south.add(buttons, BorderLayout.SOUTH);
        content.add(form, BorderLayout.CENTER);
        content.add(south, BorderLayout.SOUTH);
        setContentPane(content);
        getRootPane().setDefaultButton(saveButton);
        getRootPane().registerKeyboardAction(e -> dispose(), KeyStroke.getKeyStroke("ESCAPE"),
                JComponent.WHEN_IN_FOCUSED_WINDOW);
    }

    protected void addRow(String label, JComponent field) {
        GridBagConstraints c = new GridBagConstraints();
        c.gridy = row++;
        c.insets = new Insets(4, 0, 4, 12);
        c.anchor = GridBagConstraints.NORTHWEST;
        JLabel text = new JLabel(label);
        text.setFont(Theme.BOLD);
        text.setForeground(Theme.MUTED);
        form.add(text, c);
        c.gridx = 1;
        c.weightx = 1;
        c.fill = GridBagConstraints.HORIZONTAL;
        c.insets = new Insets(4, 0, 4, 0);
        form.add(field, c);
    }

    /** Adds a component that spans both columns. */
    protected void addWide(JComponent component) {
        GridBagConstraints c = new GridBagConstraints();
        c.gridy = row++;
        c.gridwidth = 2;
        c.weightx = 1;
        c.weighty = 1;
        c.fill = GridBagConstraints.BOTH;
        c.insets = new Insets(6, 0, 6, 0);
        form.add(component, c);
    }

    /** Validates and stores the input. Throw a GarageFlowException to keep the dialog open. */
    protected abstract void save();

    protected void showError(String message) {
        error.setText("<html>" + message.replace("<", "&lt;") + "</html>");
        pack();
    }

    private void trySave() {
        try {
            save();
            saved = true;
            dispose();
        } catch (GarageFlowException e) {
            showError(e.getMessage());
        } catch (RuntimeException e) {
            ErrorHandler.show(this, e);
        }
    }

    /** Shows the dialog and waits. @return true if the data was saved */
    public boolean showDialog() {
        pack();
        setMinimumSize(getSize());
        setLocationRelativeTo(getOwner());
        setVisible(true);
        return saved;
    }
}
