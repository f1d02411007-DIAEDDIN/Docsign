package com.hosny.docsign.ui;

import com.hosny.docsign.service.KeyService;
import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.nio.file.Files;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.JScrollPane;
import javax.swing.JTextArea;
import javax.swing.SwingWorker;

/** Key generation: creates the RSA key pair and the protected keystore. */
public class KeyPanel extends JPanel {

    private final JPasswordField passwordField = new JPasswordField(24);
    private final JPasswordField confirmField = new JPasswordField(24);
    private final JButton generateButton = new JButton("Generate key pair");
    private final JTextArea fingerprintArea = new JTextArea(3, 48);
    private final JLabel statusLabel = new JLabel("No keys yet. Choose a password and generate your key pair.");

    public KeyPanel() {
        super(new BorderLayout(8, 8));
        JPanel form = new JPanel(new GridBagLayout());
        GridBagConstraints c = new GridBagConstraints();
        c.insets = new Insets(4, 6, 4, 6);
        c.anchor = GridBagConstraints.WEST;
        c.fill = GridBagConstraints.HORIZONTAL;
        c.weightx = 1.0;
        passwordField.setPreferredSize(new Dimension(240, 26));
        confirmField.setPreferredSize(new Dimension(240, 26));

        c.gridx = 0; c.gridy = 0; form.add(new JLabel("Key password:"), c);
        c.gridx = 1; form.add(passwordField, c);
        c.gridx = 0; c.gridy = 1; form.add(new JLabel("Confirm password:"), c);
        c.gridx = 1; form.add(confirmField, c);
        c.gridx = 1; c.gridy = 2; form.add(generateButton, c);
        c.gridx = 0; c.gridy = 3; form.add(new JLabel("Public key fingerprint:"), c);
        fingerprintArea.setEditable(false);
        fingerprintArea.setLineWrap(true);
        fingerprintArea.setWrapStyleWord(true);
        JScrollPane fpScroll = new JScrollPane(fingerprintArea);
        fpScroll.setPreferredSize(new Dimension(430, 64));
        c.gridx = 1; form.add(fpScroll, c);
        c.gridx = 0; c.gridy = 4; c.gridwidth = 2;
        form.add(new JLabel("Keys are stored in " + MainFrame.KEY_DIR
                + " — the private key only in encrypted form."), c);

        add(form, BorderLayout.CENTER);
        add(statusLabel, BorderLayout.SOUTH);

        generateButton.addActionListener(e -> generateKeys());
        showExistingFingerprint();
    }

    private void showExistingFingerprint() {
        if (Files.exists(MainFrame.DEFAULT_PUBLIC_KEY)) {
            try {
                fingerprintArea.setText(KeyService.fingerprint(MainFrame.DEFAULT_PUBLIC_KEY));
                statusLabel.setText("Existing keys found. Generating again will replace them.");
            } catch (Exception ignored) {
                // unreadable key file: leave the default text
            }
        }
    }

    private void generateKeys() {
        char[] pw = passwordField.getPassword();
        char[] pw2 = confirmField.getPassword();
        if (!java.util.Arrays.equals(pw, pw2)) {
            JOptionPane.showMessageDialog(this, "Passwords do not match.", "DocSign",
                    JOptionPane.WARNING_MESSAGE);
            return;
        }
        if (Files.exists(MainFrame.DEFAULT_KEYSTORE)) {
            int choice = JOptionPane.showConfirmDialog(this,
                    "Keys already exist. Replace them? Old signatures will no longer verify "
                            + "with the new public key.",
                    "DocSign", JOptionPane.OK_CANCEL_OPTION, JOptionPane.WARNING_MESSAGE);
            if (choice != JOptionPane.OK_OPTION) return;
        }
        generateButton.setEnabled(false);
        generateButton.setText("Generating…");
        statusLabel.setText("Generating a 3072-bit RSA key pair…");
        new SwingWorker<String, Void>() {
            @Override protected String doInBackground() throws Exception {
                Files.createDirectories(MainFrame.KEY_DIR);
                return KeyService.createKeys(MainFrame.DEFAULT_KEYSTORE, MainFrame.DEFAULT_PUBLIC_KEY, pw);
            }
            @Override protected void done() {
                generateButton.setEnabled(true);
                generateButton.setText("Generate key pair");
                try {
                    String fp = get();
                    fingerprintArea.setText(fp);
                    statusLabel.setText("Keys created. Share your public key file and compare "
                            + "this fingerprint with your recipients.");
                } catch (Exception ex) {
                    statusLabel.setText("Key generation failed.");
                    JOptionPane.showMessageDialog(KeyPanel.this, rootCause(ex), "DocSign",
                            JOptionPane.ERROR_MESSAGE);
                }
            }
        }.execute();
    }

    static String rootCause(Throwable t) {
        Throwable cause = t;
        while (cause.getCause() != null) cause = cause.getCause();
        return cause.getMessage() != null ? cause.getMessage() : cause.toString();
    }
}
