package com.hosny.docsign.crypto;

import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.PublicKey;
import java.security.Signature;
import java.security.SignatureException;

/** RSASSA-PSS verification matching {@link DocumentSigner}. */
public final class DocumentVerifier {

    private DocumentVerifier() {}

    /**
     * Returns true only if the signature is valid for the exact bytes of the file
     * under the given public key. A corrupted signature encoding counts as invalid,
     * not as an error.
     */
    public static boolean verify(Path file, byte[] signature, PublicKey key) throws Exception {
        Signature sig = Signature.getInstance("RSASSA-PSS");
        sig.setParameter(DocumentSigner.PSS);
        sig.initVerify(key);
        try (InputStream in = Files.newInputStream(file)) {
            byte[] buf = new byte[8192];
            int n;
            while ((n = in.read(buf)) != -1) sig.update(buf, 0, n);
        }
        try {
            return sig.verify(signature);
        } catch (SignatureException e) {
            return false;
        }
    }
}
