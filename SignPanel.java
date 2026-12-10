package com.hosny.docsign.ui;

import com.hosny.docsign.crypto.HashUtil;
import com.hosny.docsign.model.SignaturePackage;
import com.hosny.docsign.service.KeyService;
import com.hosny.docsign.service.SigningService;
import java.awt.BorderLayout;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.io.File;
import java.nio.file.Path;
import javax.swing.JButton;
import javax.swing.JFileChooser;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.JTextField;
import javax.swing.SwingWorker;

/** Signing: pick a document, unlock the private key, write the signature package. */
public class SignPanel extends JPanel {

    private final JTextField documentField = new JTextField(36);
    private final JPasswordField passwordField = new JPasswordField(24);
    private final JTextField digestField = new JTextField(36);
    private final JButton signButton = new JButton("Sign document");
    private final JLabel statusLabel = new JLabel("Choose a document to sign.");
    private Path document;

    public SignPanel() {
        super(new BorderLayout(8, 8));
        JPanel form = new JPanel(new GridBagLayout());
        GridBagConstraints c = new GridBagConstraints();
        c.insets = new Insets(4, 6, 4, 6);
        c.anchor = GridBagConstraints.WEST;
        c.fill = GridBagConstraints.HORIZONTAL;
        c.weightx = 1.0;

        JButton browse = new JButton("Browse…");
        c.gridx = 0; c.gridy = 0; form.add(new JLabel("Document:"), c);
        c.gridx = 1; form.add(documentField, c);
        c.gridx = 2; form.add(browse, c);
        c.gridx = 0; c.gridy = 1; form.add(new JLabel("Key password:"), c);
        c.gridx = 1; form.add(passwordField, c);
        c.gridx = 0; c.gridy = 2; form.add(new JLabel("SHA-256 digest:"), c);
        digestField.setEditable(false);
        c.gridx = 1; form.add(digestField, c);
        c.gridx = 1; c.gridy = 3; form.add(signButton, c);
        c.gridx = 0; c.gridy = 4; c.gridwidth = 3;
        form.add(new JLabel("The signature package (.sig + .sig.json) is written next to the document."), c);

        add(form, BorderLayout.CENTER);
        add(statusLabel, BorderLayout.SOUTH);

        browse.addActionListener(e -> chooseDocument());
        signButton.addActionListener(e -> sign());
    }

    private void chooseDocument() {
        JFileChooser chooser = new JFileChooser();
        if (chooser.showOpenDialog(this) == JFileChooser.APPROVE_OPTION) {
            File f = chooser.getSelectedFile();
            document = f.toPath();
            documentField.setText(f.getAbsolutePath());
            statusLabel.setText("Computing digest…");
            new SwingWorker<String, Void>() {
                @Override protected String doInBackground() throws Exception {
                    return HashUtil.toHex(HashUtil.sha256(document));
                }
                @Override protected void done() {
                    try {
                        digestField.setText(get());
                        statusLabel.setText("Ready to sign.");
                    } catch (Exception ex) {
                        statusLabel.setText("Could not read the document.");
                    }
                }
            }.execute();
        }
    }

    private void sign() {
        if (document == null) {
            JOptionPane.showMessageDialog(this, "Choose a document first.", "DocSign",
                    JOptionPane.WARNING_MESSAGE);
            return;
        }
        signButton.setEnabled(false);
        signButton.setText("Signing…");
        statusLabel.setText("Signing…");
        char[] pw = passwordField.getPassword();
        new SwingWorker<SignaturePackage, Void>() {
            @Override protected SignaturePackage doInBackground() throws Exception {
                var priv = KeyService.loadPrivateKey(MainFrame.DEFAULT_KEYSTORE, pw);
                var pub = KeyService.loadPublicKey(MainFrame.DEFAULT_PUBLIC_KEY);
                return SigningService.signDocument(document, priv, pub);
            }
            @Override protected void done() {
                signButton.setEnabled(true);
                signButton.setText("Sign document");
                try {
                    SignaturePackage pkg = get();
                    statusLabel.setText("Signed at " + pkg.signedAt()
                            + " — send the document together with its .sig and .sig.json files.");
                } catch (Exception ex) {
                    statusLabel.setText("Signing failed.");
                    JOptionPane.showMessageDialog(SignPanel.this,
                            "Could not sign. Check the key password.\n" + KeyPanel.rootCause(ex),
                            "DocSign", JOptionPane.ERROR_MESSAGE);
                }
            }
        }.execute();
    }
}
