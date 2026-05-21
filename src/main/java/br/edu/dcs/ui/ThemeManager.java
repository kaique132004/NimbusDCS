package br.edu.dcs.ui;

import javax.swing.*;
import java.awt.*;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

/**
 * Gerenciador de tema manual (Dark / Light).
 * Seleção feita pelo agente na barra superior — sem detecção automática.
 */
public class ThemeManager {
    public enum Theme { DARK, LIGHT }

    private static Theme current = Theme.DARK;
    private static final List<Consumer<Theme>> listeners = new ArrayList<>();

    public static Theme get() { return current; }
    public static boolean isDark() { return current == Theme.DARK; }

    public static void set(Theme t) {
        current = t;
        DcsTheme.applyTheme(t);
        listeners.forEach(l -> l.accept(t));
    }

    public static void toggle() {
        set(current == Theme.DARK ? Theme.LIGHT : Theme.DARK);
    }

    /** Registra callback chamado sempre que o tema mudar. */
    public static void onChange(Consumer<Theme> listener) {
        listeners.add(listener);
    }

    /** Repinta recursivamente todos os componentes de uma janela. */
    public static void repaintAll(Window w) {
        SwingUtilities.invokeLater(() -> {
            applyToAll(w);
            w.repaint();
            w.revalidate();
        });
    }

    public static void applyToAll(Container c) {
        DcsTheme.applyComponent(c);
        for (Component child : c.getComponents())
            if (child instanceof Container) applyToAll((Container) child);
    }
}
