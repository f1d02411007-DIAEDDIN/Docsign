package com.hosny.docsign.model;

/** Outcome of a verification: valid, or invalid with a human-readable reason. */
public record VerificationResult(boolean valid, String detail,
                                 String documentSha256, String signerFingerprint, String signedAt) {

    public static VerificationResult valid(String sha, String fingerprint, String signedAt) {
        return new VerificationResult(true,
                "Signature is valid: the document is authentic and unchanged since signing.",
                sha, fingerprint, signedAt);
    }

    public static VerificationResult invalid(String reason, String sha) {
        return new VerificationResult(false, reason, sha, "", "");
    }
}
