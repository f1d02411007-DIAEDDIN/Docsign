package com.hosny.docsign.model;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Base64;

/**
 * A detached signature package: two files written next to the signed document.
 *   &lt;name&gt;.sig       — Base64-encoded RSASSA-PSS signature
 *   &lt;name&gt;.sig.json  — metadata: file name, SHA-256 digest, algorithm,
 *                            signer fingerprint, signing time (ISO-8601)
 * The original document is never modified.
 */
public record SignaturePackage(String fileName, String sha256Hex, String algorithm,
                               String signerFingerprint, String signedAt, byte[] signature) {

    public Path writeTo(Path directory) throws Exception {
        Path sigFile = directory.resolve(fileName + ".sig");
        Path metaFile = directory.resolve(fileName + ".sig.json");
        Files.writeString(sigFile, Base64.getMimeEncoder(64, "\n".getBytes()).encodeToString(signature) + "\n");
        Files.writeString(metaFile, toJson());
        return sigFile;
    }

    public String toJson() {
        return "{\n"
                + "  \"fileName\": \"" + escape(fileName) + "\",\n"
                + "  \"sha256\": \"" + sha256Hex + "\",\n"
                + "  \"algorithm\": \"" + algorithm + "\",\n"
                + "  \"signerFingerprint\": \"" + escape(signerFingerprint) + "\",\n"
                + "  \"signedAt\": \"" + signedAt + "\"\n"
                + "}\n";
    }

    /** Reads the signature bytes from a .sig file and the metadata from its .sig.json. */
    public static SignaturePackage readFrom(Path sigFile) throws Exception {
        String b64 = Files.readString(sigFile).replaceAll("\\s", "");
        byte[] signature = Base64.getDecoder().decode(b64);
        Path metaFile = sigFile.resolveSibling(sigFile.getFileName().toString() + ".json");
        String json = Files.readString(metaFile);
        return new SignaturePackage(
                extract(json, "fileName"), extract(json, "sha256"), extract(json, "algorithm"),
                extract(json, "signerFingerprint"), extract(json, "signedAt"), signature);
    }

    private static String escape(String s) {
        return s.replace("\\", "\\\\").replace("\"", "\\\"");
    }

    private static String extract(String json, String key) {
        String marker = "\"" + key + "\": \"";
        int i = json.indexOf(marker);
        if (i < 0) return "";
        int start = i + marker.length();
        int end = json.indexOf('"', start);
        return json.substring(start, end).replace("\\\"", "\"").replace("\\\\", "\\");
    }
}
