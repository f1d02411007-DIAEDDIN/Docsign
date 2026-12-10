package com.hosny.docsign.ui;

import java.nio.file.Path;
import java.nio.file.Paths;
import javax.swing.JFrame;
import javax.swing.JTabbedPane;

/** Main window: three tabs — Keys, Sign, Verify. */
public class MainFrame extends JFrame {

    /** Default folder for the keystore and the public key file. */
    public static final Path KEY_DIR = Paths.get(System.getProperty("user.home"), "DocSign", "keys");
    public static final Path DEFAULT_KEYSTORE = KEY_DIR.resolve("private.key");
    public static final Path DEFAULT_PUBLIC_KEY = KEY_DIR.resolve("public.pub");

    public MainFrame() {
        super("DocSign — Digital Document Signing");
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        JTabbedPane tabs = new JTabbedPane();
        tabs.addTab("1. Keys", new KeyPanel());
        tabs.addTab("2. Sign", new SignPanel());
        tabs.addTab("3. Verify", new VerifyPanel());
        add(tabs);
        setSize(640, 430);
        setLocationRelativeTo(null);
    }
}
