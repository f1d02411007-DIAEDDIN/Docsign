package com.hosny.docsign;

import com.hosny.docsign.ui.MainFrame;
import javax.swing.SwingUtilities;
import javax.swing.UIManager;

/** DocSign entry point. */
public final class DocSignApp {

    private DocSignApp() {}

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            try {
                UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName());
            } catch (Exception ignored) {
                // fall back to the default look and feel
            }
            new MainFrame().setVisible(true);
        });
    }
}
