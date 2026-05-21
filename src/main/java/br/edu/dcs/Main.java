package br.edu.dcs;

import br.edu.dcs.service.AppContext;
import br.edu.dcs.ui.MainFrame;

import javax.swing.*;

public class Main {
    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            try {
                UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName());
            } catch (Exception ignored) {}

            AppContext ctx = new AppContext();
            MainFrame frame = new MainFrame(ctx);
            frame.setVisible(true);
        });
    }
}
