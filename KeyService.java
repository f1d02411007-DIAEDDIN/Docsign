package com.hosny.docsign.service;

import com.hosny.docsign.crypto.HashUtil;
import com.hosny.docsign.crypto.KeyManager;
import java.nio.file.Path;
import java.security.KeyPair;
import java.security.PrivateKey;
import java.security.PublicKey;

/** Key operations used by the UI: creation, loading, export, fingerprints. */
public final class KeyService {

    public static final int DEFAULT_KEY_BITS = 3072;

    private KeyService() {}

    /** Generates a key pair and stores it: encrypted private key + public key file. */
    public static String createKeys(Path keystoreFile, Path publicKeyFile, char[] password) throws Exception {
        if (password == null || password.length < 8) {
            throw new IllegalArgumentException("Password must be at least 8 characters.");
        }
        KeyPair kp = KeyManager.generateKeyPair(DEFAULT_KEY_BITS);
        KeyManager.savePrivateKey(keystoreFile, kp.getPrivate(), password);
        KeyManager.savePublicKey(publicKeyFile, kp.getPublic());
        return HashUtil.fingerprint(kp.getPublic());
    }

    public static PrivateKey loadPrivateKey(Path keystoreFile, char[] password) throws Exception {
        return KeyManager.loadPrivateKey(keystoreFile, password);
    }

    public static PublicKey loadPublicKey(Path publicKeyFile) throws Exception {
        return KeyManager.loadPublicKey(publicKeyFile);
    }

    public static String fingerprint(Path publicKeyFile) throws Exception {
        return HashUtil.fingerprint(KeyManager.loadPublicKey(publicKeyFile));
    }
}
