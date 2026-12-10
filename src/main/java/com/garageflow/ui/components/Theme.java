package com.garageflow.ui.components;

import java.awt.Color;
import java.awt.Font;
import java.util.logging.Level;
import java.util.logging.Logger;
import javax.swing.UIManager;
import javax.swing.plaf.ColorUIResource;
import javax.swing.plaf.FontUIResource;

/** The design system: colours, fonts and Look and Feel set-up. */
public final class Theme {
    public static final Color SIDEBAR = new Color(0x0A0E13);
    public static final Color SIDEBAR_HOVER = new Color(0x18222D);
    public static final Color SIDEBAR_TEXT = new Color(0xA9B4C3);
    public static final Color BACKGROUND = new Color(0x0F141B);
    public static final Color CARD = new Color(0x182029);
    /** Fill of inputs, tables, dialogs and bars (was white in the light theme). */
    public static final Color SURFACE = new Color(0x182029);
    public static final Color BORDER = new Color(0x2B3745);
    public static final Color ACCENT = new Color(0x3B82F6);
    public static final Color ACCENT_DARK = new Color(0x2563EB);
    public static final Color TEXT = new Color(0xE5EAF0);
    public static final Color MUTED = new Color(0x93A1B1);
    public static final Color SUCCESS = new Color(0x22C55E);
    public static final Color WARNING = new Color(0xF59E0B);
    public static final Color DANGER = new Color(0xEF4444);
    public static final Color STRIPE = new Color(0x1D2733);
    public static final Color SELECTION = new Color(0x1E3A5F);
    public static final Color HEADER = new Color(0x202B38);
    public static final Color BUTTON_HOVER = new Color(0x243140);
    public static final Color DISABLED = new Color(0x2A3441);
    public static final Color INACTIVE_TEXT = new Color(0x6B7787);

    public static final Font BASE = new Font("Segoe UI", Font.PLAIN, 13);
    public static final Font BOLD = BASE.deriveFont(Font.BOLD);
    public static final Font TITLE = BASE.deriveFont(Font.BOLD, 22f);
    public static final Font HEADING = BASE.deriveFont(Font.BOLD, 15f);
    public static final Font BIG_NUMBER = BASE.deriveFont(Font.BOLD, 26f);
    public static final Font SMALL = BASE.deriveFont(12f);

    private Theme() {
    }

    /** Installs Nimbus with the GarageFlow colours; falls back to the default look if unavailable. */
    public static void install() {
        try {
            for (UIManager.LookAndFeelInfo info : UIManager.getInstalledLookAndFeels()) {
                if ("Nimbus".equals(info.getName())) {
                    UIManager.setLookAndFeel(info.getClassName());
                    break;
                }
            }
        } catch (ReflectiveOperationException | javax.swing.UnsupportedLookAndFeelException e) {
            Logger.getLogger(Theme.class.getName()).log(Level.WARNING, "Nimbus is not available", e);
        }
        UIManager.put("nimbusBase", new Color(0x1E2A38));
        UIManager.put("nimbusBlueGrey", new Color(0x2F3C4C));
        UIManager.put("nimbusFocus", ACCENT);
        UIManager.put("nimbusSelectionBackground", ACCENT);
        UIManager.put("nimbusSelectedText", Color.WHITE);
        UIManager.put("nimbusDisabledText", INACTIVE_TEXT);
        UIManager.put("nimbusBorder", BORDER);
        UIManager.put("control", BACKGROUND);
        UIManager.put("info", CARD);
        UIManager.put("menu", CARD);
        UIManager.put("text", TEXT);
        UIManager.put("textForeground", TEXT);
        UIManager.put("nimbusLightBackground", SURFACE);
        UIManager.put("Table.alternateRowColor", STRIPE);
        UIManager.put("Table.background", new ColorUIResource(SURFACE));
        UIManager.put("Table.foreground", new ColorUIResource(TEXT));
        UIManager.put("Panel.background", new ColorUIResource(BACKGROUND));
        UIManager.put("OptionPane.background", new ColorUIResource(BACKGROUND));
        UIManager.put("ScrollPane.background", new ColorUIResource(BACKGROUND));
        UIManager.put("ComboBox.selectionBackground", new ColorUIResource(SELECTION));
        UIManager.put("ComboBox.selectionForeground", new ColorUIResource(TEXT));
        UIManager.put("List.selectionBackground", new ColorUIResource(SELECTION));
        UIManager.put("List.selectionForeground", new ColorUIResource(TEXT));
        UIManager.put("ToolTip.background", new ColorUIResource(HEADER));
        UIManager.put("ToolTip.foreground", new ColorUIResource(TEXT));
        UIManager.put("Table.showGrid", Boolean.FALSE);
        UIManager.put("defaultFont", new FontUIResource(BASE));
        UIManager.put("OptionPane.messageFont", new FontUIResource(BASE));
        UIManager.put("OptionPane.buttonFont", new FontUIResource(BASE));
    }
}
