package com.hosny.docsign.crypto;

import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.PrivateKey;
import java.security.Signature;
import java.security.spec.MGF1ParameterSpec;
import java.security.spec.PSSParameterSpec;

/** RSASSA-PSS signing (SHA-256, MGF1-SHA-256, salt length 32, trailer field 1). */
public final class DocumentSigner {

    public static final PSSParameterSpec PSS =
            new PSSParameterSpec("SHA-256", "MGF1", MGF1ParameterSpec.SHA256, 32, 1);
    public static final String ALGORITHM_ID = "RSASSA-PSS/SHA-256";

    private DocumentSigner() {}

    /** Signs the exact bytes of the file, streamed in blocks. */
    public static byte[] sign(Path file, PrivateKey key) throws Exception {
        Signature sig = Signature.getInstance("RSASSA-PSS");
        sig.setParameter(PSS);
        sig.initSign(key);
        try (InputStream in = Files.newInputStream(file)) {
            byte[] buf = new byte[8192];
            int n;
            while ((n = in.read(buf)) != -1) sig.update(buf, 0, n);
        }
        return sig.sign();
    }
}
