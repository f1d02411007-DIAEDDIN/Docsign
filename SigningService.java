package com.hosny.docsign.service;

import com.hosny.docsign.crypto.DocumentSigner;
import com.hosny.docsign.crypto.DocumentVerifier;
import com.hosny.docsign.crypto.HashUtil;
import com.hosny.docsign.model.SignaturePackage;
import com.hosny.docsign.model.VerificationResult;
import java.nio.file.Path;
import java.security.PrivateKey;
import java.security.PublicKey;
import java.time.Instant;

/** Signing and verification workflows used by the UI, tests, and benchmark. */
public final class SigningService {

    private SigningService() {}

    /**
     * Signs a document and writes the detached package (&lt;name&gt;.sig and
     * &lt;name&gt;.sig.json) into the document's directory. Returns the package.
     */
    public static SignaturePackage signDocument(Path document, PrivateKey key, PublicKey publicKey)
            throws Exception {
        byte[] signature = DocumentSigner.sign(document, key);
        SignaturePackage pkg = new SignaturePackage(
                document.getFileName().toString(),
                HashUtil.toHex(HashUtil.sha256(document)),
                DocumentSigner.ALGORITHM_ID,
                HashUtil.fingerprint(publicKey),
                Instant.now().toString(),
                signature);
        pkg.writeTo(document.toAbsolutePath().getParent());
        return pkg;
    }

    /**
     * Verifies a document against a signature package and the signer's public key.
     * The digest recorded in the metadata is checked as well, so a swapped or
     * edited metadata file is also reported.
     */
    public static VerificationResult verifyDocument(Path document, Path sigFile, PublicKey publicKey)
            throws Exception {
        SignaturePackage pkg = SignaturePackage.readFrom(sigFile);
        String actualSha = HashUtil.toHex(HashUtil.sha256(document));
        if (!actualSha.equalsIgnoreCase(pkg.sha256Hex())) {
            return VerificationResult.invalid(
                    "Document content does not match the digest recorded at signing time "
                            + "(the document was modified, or this signature belongs to another document).",
                    actualSha);
        }
        boolean ok = DocumentVerifier.verify(document, pkg.signature(), publicKey);
        if (!ok) {
            return VerificationResult.invalid(
                    "Signature verification failed (wrong public key or corrupted signature).",
                    actualSha);
        }
        String fp = HashUtil.fingerprint(publicKey);
        if (!fp.equals(pkg.signerFingerprint())) {
            return VerificationResult.invalid(
                    "This public key does not match the signer fingerprint recorded in the package.",
                    actualSha);
        }
        return VerificationResult.valid(actualSha, fp, pkg.signedAt());
    }
}
