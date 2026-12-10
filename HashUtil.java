package com.hosny.docsign.crypto;

import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.security.PublicKey;

/** SHA-256 helpers: document digests and public-key fingerprints. */
public final class HashUtil {

    private HashUtil() {}

    /** Streams the file through SHA-256; files of any size are supported. */
    public static byte[] sha256(Path file) throws Exception {
        MessageDigest md = MessageDigest.getInstance("SHA-256");
        try (InputStream in = Files.newInputStream(file)) {
            byte[] buf = new byte[8192];
            int n;
            while ((n = in.read(buf)) != -1) md.update(buf, 0, n);
        }
        return md.digest();
    }

    public static String toHex(byte[] bytes) {
        StringBuilder sb = new StringBuilder(bytes.length * 2);
        for (byte b : bytes) sb.append(String.format("%02X", b));
        return sb.toString();
    }

    /** Fingerprint of a public key: SHA-256 of its X.509 encoding, grouped for comparison. */
    public static String fingerprint(PublicKey pub) throws Exception {
        byte[] d = MessageDigest.getInstance("SHA-256").digest(pub.getEncoded());
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < d.length; i++) {
            if (i > 0) sb.append(i % 4 == 0 ? "  " : ":");
            sb.append(String.format("%02X", d[i]));
        }
        return sb.toString();
    }
}
