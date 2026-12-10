package com.hosny.docsign.crypto;

import java.nio.file.Files;
import java.nio.file.Path;
import java.security.KeyFactory;
import java.security.KeyPair;
import java.security.KeyPairGenerator;
import java.security.PrivateKey;
import java.security.PublicKey;
import java.security.SecureRandom;
import java.security.spec.PKCS8EncodedKeySpec;
import java.security.spec.X509EncodedKeySpec;
import java.util.Base64;
import java.util.List;
import javax.crypto.Cipher;
import javax.crypto.SecretKey;
import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.GCMParameterSpec;
import javax.crypto.spec.PBEKeySpec;
import javax.crypto.spec.SecretKeySpec;

/**
 * RSA key generation and protected storage.
 * The private key is stored only as AES-256-GCM ciphertext under a key derived
 * from the user's password with PBKDF2-HMAC-SHA256 (210,000 iterations).
 * Keystore file format: three Base64 lines — salt | nonce | ciphertext.
 */
public final class KeyManager {

    private static final int PBKDF2_ITERATIONS = 210_000;

    private KeyManager() {}

    public static KeyPair generateKeyPair(int bits) throws Exception {
        KeyPairGenerator g = KeyPairGenerator.getInstance("RSA");
        g.initialize(bits, new SecureRandom());
        return g.generateKeyPair();
    }

    private static SecretKey deriveKey(char[] password, byte[] salt) throws Exception {
        PBEKeySpec spec = new PBEKeySpec(password, salt, PBKDF2_ITERATIONS, 256);
        byte[] raw = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256")
                .generateSecret(spec).getEncoded();
        return new SecretKeySpec(raw, "AES");
    }

    public static void savePrivateKey(Path out, PrivateKey key, char[] password) throws Exception {
        SecureRandom rnd = new SecureRandom();
        byte[] salt = new byte[16]; rnd.nextBytes(salt);
        byte[] nonce = new byte[12]; rnd.nextBytes(nonce);
        Cipher c = Cipher.getInstance("AES/GCM/NoPadding");
        c.init(Cipher.ENCRYPT_MODE, deriveKey(password, salt), new GCMParameterSpec(128, nonce));
        byte[] ct = c.doFinal(key.getEncoded());
        Base64.Encoder b64 = Base64.getEncoder();
        Files.write(out, List.of(
                b64.encodeToString(salt), b64.encodeToString(nonce), b64.encodeToString(ct)));
    }

    /**
     * Loads the private key. A wrong password or a tampered file fails the GCM
     * tag check (AEADBadTagException) and no key material is released.
     */
    public static PrivateKey loadPrivateKey(Path in, char[] password) throws Exception {
        List<String> lines = Files.readAllLines(in);
        Base64.Decoder b64 = Base64.getDecoder();
        byte[] salt = b64.decode(lines.get(0).trim());
        byte[] nonce = b64.decode(lines.get(1).trim());
        byte[] ct = b64.decode(lines.get(2).trim());
        Cipher c = Cipher.getInstance("AES/GCM/NoPadding");
        c.init(Cipher.DECRYPT_MODE, deriveKey(password, salt), new GCMParameterSpec(128, nonce));
        byte[] pkcs8 = c.doFinal(ct);
        return KeyFactory.getInstance("RSA").generatePrivate(new PKCS8EncodedKeySpec(pkcs8));
    }

    /** Public keys are not secret: stored as Base64 of the X.509 encoding. */
    public static void savePublicKey(Path out, PublicKey key) throws Exception {
        String body = Base64.getMimeEncoder(64, "\n".getBytes()).encodeToString(key.getEncoded());
        Files.writeString(out, "-----BEGIN DOCSIGN PUBLIC KEY-----\n" + body
                + "\n-----END DOCSIGN PUBLIC KEY-----\n");
    }

    public static PublicKey loadPublicKey(Path in) throws Exception {
        String text = Files.readString(in)
                .replace("-----BEGIN DOCSIGN PUBLIC KEY-----", "")
                .replace("-----END DOCSIGN PUBLIC KEY-----", "")
                .replaceAll("\\s", "");
        byte[] x509 = Base64.getDecoder().decode(text);
        return KeyFactory.getInstance("RSA").generatePublic(new X509EncodedKeySpec(x509));
    }
}
