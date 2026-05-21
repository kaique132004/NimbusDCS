package br.edu.dcs.ui;

import javax.swing.*;
import javax.swing.border.Border;
import java.awt.*;

/**
 * Tema visual do DCS — Dark e Light, seleção manual pelo agente.
 * Não usa detecção automática do SO.
 */
public class DcsTheme {

    // ── Dark palette ──────────────────────────────────────────────────
    private static final Color D_BG_DARK    = new Color(0x1A2332);
    private static final Color D_BG_PANEL   = new Color(0x243447);
    private static final Color D_HEADER_BG  = new Color(0x0D1B2A);
    private static final Color D_TEXT_MAIN  = new Color(0x252525);
    private static final Color D_TEXT_DIM   = new Color(0x8A9BB0);
    private static final Color D_ACCENT     = new Color(0x0078D4);
    private static final Color D_ACCENT2    = new Color(0x00A8E8);
    private static final Color D_GRID       = new Color(0x1A2332);
    private static final Color D_SEL_BG     = new Color(0x0078D4);
    private static final Color D_ROW_ALT    = new Color(0x1E2D40);

    // ── Light palette ─────────────────────────────────────────────────
    private static final Color L_BG_DARK    = new Color(0xF0F4F8);
    private static final Color L_BG_PANEL   = new Color(0xFFFFFF);
    private static final Color L_HEADER_BG  = new Color(0x003366);
    private static final Color L_TEXT_MAIN  = new Color(0x1A1A2E);
    private static final Color L_TEXT_DIM   = new Color(0x5A6070);
    private static final Color L_ACCENT     = new Color(0x0062AD);
    private static final Color L_ACCENT2    = new Color(0x007BCC);
    private static final Color L_GRID       = new Color(0xDDE3EA);
    private static final Color L_SEL_BG     = new Color(0x0062AD);
    private static final Color L_ROW_ALT    = new Color(0xEEF3F8);

    // ── Semantic (shared) ─────────────────────────────────────────────
    public static final Color SUCCESS = new Color(0x00C853);
    public static final Color WARNING = new Color(0xFFAB00);
    public static final Color DANGER  = new Color(0xFF5252);

    // ── Current resolved values (start dark) ─────────────────────────
    public static Color BG_DARK   = D_BG_DARK;
    public static Color BG_PANEL  = D_BG_PANEL;
    public static Color HEADER_BG = D_HEADER_BG;
    public static Color TEXT_MAIN = D_TEXT_MAIN;
    public static Color TEXT_DIM  = D_TEXT_DIM;
    public static Color ACCENT    = D_ACCENT;
    public static Color ACCENT2   = D_ACCENT2;
    public static Color GRID_COLOR = D_GRID;
    public static Color SEL_BG    = D_SEL_BG;

    // ── Fonts ─────────────────────────────────────────────────────────
    public static final Font FONT_MONO  = new Font("Consolas", Font.PLAIN, 12);
    public static final Font FONT_LABEL = new Font("Segoe UI", Font.PLAIN, 12);
    public static final Font FONT_BOLD  = new Font("Segoe UI", Font.BOLD, 12);
    public static final Font FONT_TITLE = new Font("Segoe UI", Font.BOLD, 14);
    public static final Font FONT_SMALL = new Font("Segoe UI", Font.PLAIN, 11);
    public static final Font FONT_CMD   = new Font("Consolas", Font.BOLD, 13);

    // ── Theme switching ───────────────────────────────────────────────
    public static void applyTheme(ThemeManager.Theme t) {
        boolean dark = t == ThemeManager.Theme.DARK;
        BG_DARK    = dark ? D_BG_DARK    : L_BG_DARK;
        BG_PANEL   = dark ? D_BG_PANEL   : L_BG_PANEL;
        HEADER_BG  = dark ? D_HEADER_BG  : L_HEADER_BG;
        TEXT_MAIN  = dark ? D_TEXT_MAIN  : L_TEXT_MAIN;
        TEXT_DIM   = dark ? D_TEXT_DIM   : L_TEXT_DIM;
        ACCENT     = dark ? D_ACCENT     : L_ACCENT;
        ACCENT2    = dark ? D_ACCENT2    : L_ACCENT2;
        GRID_COLOR = dark ? D_GRID       : L_GRID;
        SEL_BG     = dark ? D_SEL_BG     : L_SEL_BG;
    }

    /** Aplica as cores do tema atual a um componente individual. */
    public static void applyComponent(Component c) {
        if (c instanceof JTable t) {
            t.setBackground(BG_PANEL); t.setForeground(TEXT_MAIN);
            t.setGridColor(GRID_COLOR); t.setSelectionBackground(SEL_BG);
            t.setSelectionForeground(Color.WHITE);
            if (t.getTableHeader() != null) {
                t.getTableHeader().setBackground(HEADER_BG);
                t.getTableHeader().setForeground(ACCENT2);
            }
        } else if (c instanceof JTextArea ta) {
            ta.setBackground(BG_DARK); ta.setForeground(TEXT_MAIN);
            ta.setCaretColor(TEXT_MAIN);
        } else if (c instanceof JTextField tf) {
            tf.setBackground(BG_DARK); tf.setForeground(TEXT_MAIN);
            tf.setCaretColor(TEXT_MAIN);
        } else if (c instanceof JScrollPane sp) {
            sp.getViewport().setBackground(BG_PANEL);
        } else if (c instanceof JLabel l) {
            // preserve colored labels (SUCCESS/DANGER)
            if (l.getForeground().equals(Color.WHITE)) return;
        } else if (c instanceof JPanel p) {
            if (!p.getBackground().equals(HEADER_BG))
                p.setBackground(BG_DARK);
        }
    }

    // ── Factory helpers ───────────────────────────────────────────────
    public static Border panelBorder(String title) {
        return BorderFactory.createTitledBorder(
                BorderFactory.createLineBorder(ACCENT, 1),
                title, 0, 0, FONT_BOLD, ACCENT2);
    }

    public static JButton primaryButton(String text) {
        JButton b = new JButton(text);
        b.setBackground(ACCENT); b.setForeground(Color.WHITE);
        b.setFont(FONT_BOLD); b.setFocusPainted(false);
        b.setBorderPainted(false);
        b.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        return b;
    }

    public static JButton dangerButton(String text) {
        JButton b = primaryButton(text); b.setBackground(DANGER); return b;
    }

    public static JButton successButton(String text) {
        JButton b = primaryButton(text);
        b.setBackground(SUCCESS); b.setForeground(Color.BLACK); return b;
    }

    public static JButton warningButton(String text) {
        JButton b = primaryButton(text);
        b.setBackground(WARNING); b.setForeground(Color.BLACK); return b;
    }

    public static JTextField styledField() {
        JTextField f = new JTextField();
        f.setBackground(BG_DARK); f.setForeground(TEXT_MAIN);
        f.setCaretColor(TEXT_MAIN); f.setFont(FONT_MONO);
        f.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(ACCENT, 1),
                BorderFactory.createEmptyBorder(3, 6, 3, 6)));
        return f;
    }

    public static JLabel headerLabel(String text) {
        JLabel l = new JLabel(text); l.setFont(FONT_TITLE); l.setForeground(ACCENT2); return l;
    }

    public static JLabel fieldLabel(String text) {
        JLabel l = new JLabel(text); l.setFont(FONT_LABEL); l.setForeground(TEXT_DIM); return l;
    }

    public static void styleTable(JTable table) {
        table.setBackground(BG_PANEL); table.setForeground(TEXT_MAIN);
        table.setFont(FONT_MONO); table.setGridColor(GRID_COLOR);
        table.setSelectionBackground(SEL_BG); table.setSelectionForeground(Color.WHITE);
        table.setRowHeight(22);
        table.getTableHeader().setBackground(HEADER_BG);
        table.getTableHeader().setForeground(ACCENT2);
        table.getTableHeader().setFont(FONT_BOLD);
        table.setShowHorizontalLines(true); table.setShowVerticalLines(false);
        table.setIntercellSpacing(new Dimension(0, 1));
    }

    public static JScrollPane styledScroll(JTable table) {
        JScrollPane sp = new JScrollPane(table);
        sp.getViewport().setBackground(BG_PANEL);
        sp.setBorder(BorderFactory.createLineBorder(ACCENT, 1));
        return sp;
    }

    public static void applyDark(JComponent c) {
        c.setBackground(BG_PANEL); c.setForeground(TEXT_MAIN);
    }
}
