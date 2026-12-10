package com.hosny.docsign.ui;

import com.hosny.docsign.model.VerificationResult;
import com.hosny.docsign.service.KeyService;
import com.hosny.docsign.service.SigningService;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Font;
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
import javax.swing.JTextField;
import javax.swing.SwingWorker;

/** Verification: document + signature package + signer's public key → VALID / INVALID. */
public class VerifyPanel extends JPanel {

    private final JTextField documentField = new JTextField(34);
    private final JTextField signatureField = new JTextField(34);
    private final JTextField publicKeyField = new JTextField(34);
    private final JButton verifyButton = new JButton("Verify");
    private final JLabel resultLabel = new JLabel(" ");
    private final JLabel detailLabel = new JLabel("Choose the document, its .sig file, and the signer's public key.");
    private Path document;
    private Path signatureFile;
    private Path publicKeyFile = MainFrame.DEFAULT_PUBLIC_KEY;

    public VerifyPanel() {
        super(new BorderLayout(8, 8));
        JPanel form = new JPanel(new GridBagLayout());
        GridBagConstraints c = new GridBagConstraints();
        c.insets = new Insets(4, 6, 4, 6);
        c.anchor = GridBagConstraints.WEST;
        c.fill = GridBagConstraints.HORIZONTAL;
        c.weightx = 1.0;

        c.gridx = 0; c.gridy = 0; form.add(new JLabel("Document:"), c);
        c.gridx = 1; form.add(documentField, c);
        JButton b1 = new JButton("Browse…");
        c.gridx = 2; form.add(b1, c);
        c.gridx = 0; c.gridy = 1; form.add(new JLabel("Signature (.sig):"), c);
        c.gridx = 1; form.add(signatureField, c);
        JButton b2 = new JButton("Browse…");
        c.gridx = 2; form.add(b2, c);
        c.gridx = 0; c.gridy = 2; form.add(new JLabel("Public key:"), c);
        publicKeyField.setText(publicKeyFile.toString());
        c.gridx = 1; form.add(publicKeyField, c);
        JButton b3 = new JButton("Browse…");
        c.gridx = 2; form.add(b3, c);
        c.gridx = 1; c.gridy = 3; form.add(verifyButton, c);

        resultLabel.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 20));
        c.gridx = 0; c.gridy = 4; c.gridwidth = 3; form.add(resultLabel, c);
        c.gridy = 5; form.add(detailLabel, c);

        add(form, BorderLayout.CENTER);

        b1.addActionListener(e -> {
            Path p = choose();
            if (p != null) { document = p; documentField.setText(p.toString()); }
        });
        b2.addActionListener(e -> {
            Path p = choose();
            if (p != null) { signatureFile = p; signatureField.setText(p.toString()); }
        });
        b3.addActionListener(e -> {
            Path p = choose();
            if (p != null) { publicKeyFile = p; publicKeyField.setText(p.toString()); }
        });
        verifyButton.addActionListener(e -> verify());
    }

    private Path choose() {
        JFileChooser chooser = new JFileChooser();
        if (chooser.showOpenDialog(this) == JFileChooser.APPROVE_OPTION) {
            File f = chooser.getSelectedFile();
            return f.toPath();
        }
        return null;
    }

    private void verify() {
        if (document == null || signatureFile == null || publicKeyFile == null) {
            JOptionPane.showMessageDialog(this, "Choose the document, the .sig file, and the public key.",
                    "DocSign", JOptionPane.WARNING_MESSAGE);
            return;
        }
        verifyButton.setEnabled(false);
        verifyButton.setText("Verifying…");
        resultLabel.setText(" ");
        new SwingWorker<VerificationResult, Void>() {
            @Override protected VerificationResult doInBackground() throws Exception {
                var pub = KeyService.loadPublicKey(publicKeyFile);
                return SigningService.verifyDocument(document, signatureFile, pub);
            }
            @Override protected void done() {
                verifyButton.setEnabled(true);
                verifyButton.setText("Verify");
                try {
                    VerificationResult r = get();
                    if (r.valid()) {
                        resultLabel.setText("VALID ✓");
                        resultLabel.setForeground(new Color(0, 128, 0));
                        detailLabel.setText("<html>" + r.detail()
                                + "<br>Signed at: " + r.signedAt()
                                + "<br>Signer fingerprint: " + r.signerFingerprint() + "</html>");
                    } else {
                        resultLabel.setText("INVALID ✗");
                        resultLabel.setForeground(Color.RED);
                        detailLabel.setText("<html>" + r.detail() + "</html>");
                    }
                } catch (Exception ex) {
                    resultLabel.setText("ERROR");
                    resultLabel.setForeground(Color.RED);
                    detailLabel.setText(KeyPanel.rootCause(ex));
                }
            }
        }.execute();
    }
}
