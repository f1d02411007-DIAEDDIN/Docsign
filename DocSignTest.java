package com.hosny.docsign;

import com.hosny.docsign.crypto.DocumentVerifier;
import com.hosny.docsign.crypto.KeyManager;
import com.hosny.docsign.model.SignaturePackage;
import com.hosny.docsign.model.VerificationResult;
import com.hosny.docsign.service.SigningService;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.KeyPair;
import java.security.PrivateKey;
import java.util.List;
import java.util.Random;

/**
 * Security and functional test suite (plain-Java runner, no test framework needed).
 * Run:  java -cp classes com.hosny.docsign.DocSignTest
 * Exit code 0 means every check passed.
 */
public class DocSignTest {

    private static int passed = 0;
    private static int total = 0;

    private static void check(String name, boolean ok) {
        total++;
        if (ok) passed++;
        System.out.printf("[%s] %s%n", ok ? "PASS" : "FAIL", name);
    }

    public static void main(String[] args) throws Exception {
        Path dir = Files.createTempDirectory("docsign-test");
        Random rnd = new Random(42);

        // keys + protected keystore round-trip
        KeyPair kp = KeyManager.generateKeyPair(3072);
        char[] password = "correct horse battery".toCharArray();
        Path ks = dir.resolve("private.key");
        KeyManager.savePrivateKey(ks, kp.getPrivate(), password);
        PrivateKey loaded = KeyManager.loadPrivateKey(ks, password);

        // documents
        Path docA = dir.resolve("docA.bin");
        byte[] a = new byte[100_000]; rnd.nextBytes(a); Files.write(docA, a);
        Path docB = dir.resolve("docB.bin");
        byte[] b = new byte[100_000]; rnd.nextBytes(b); Files.write(docB, b);

        // sign A through the full service (writes docA.bin.sig + docA.bin.sig.json)
        SignaturePackage pkg = SigningService.signDocument(docA, loaded, kp.getPublic());
        Path sigFile = dir.resolve("docA.bin.sig");

        // 1) round-trip through the written package files
        VerificationResult r1 = SigningService.verifyDocument(docA, sigFile, kp.getPublic());
        check("Round-trip via package files is VALID", r1.valid());

        // 2) one byte of the document flipped after signing
        byte[] tampered = a.clone(); tampered[12345] ^= 0x01;
        Path docT = dir.resolve("docT.bin"); Files.write(docT, tampered);
        VerificationResult r2 = SigningService.verifyDocument(docT, sigFile, kp.getPublic());
        check("Tampered document (1 byte) is INVALID", !r2.valid());

        // 3) signature of A presented for document B
        VerificationResult r3 = SigningService.verifyDocument(docB, sigFile, kp.getPublic());
        check("Signature of A on document B is INVALID", !r3.valid());

        // 4) verification under a different public key
        KeyPair other = KeyManager.generateKeyPair(3072);
        boolean ok4 = !DocumentVerifier.verify(docA, pkg.signature(), other.getPublic());
        check("Wrong public key is rejected", ok4);

        // 5) one byte of the signature corrupted
        byte[] badSig = pkg.signature().clone(); badSig[100] ^= 0x01;
        boolean ok5 = !DocumentVerifier.verify(docA, badSig, kp.getPublic());
        check("Corrupted signature is rejected", ok5);

        // 6) wrong keystore password
        boolean ok6 = false;
        try { KeyManager.loadPrivateKey(ks, "wrong password".toCharArray()); }
        catch (Exception e) { ok6 = true; }
        check("Wrong keystore password is rejected", ok6);

        // 7) tampered keystore ciphertext
        List<String> lines = Files.readAllLines(ks);
        char[] ct = lines.get(2).toCharArray();
        ct[10] = (ct[10] == 'A') ? 'B' : 'A';
        Path ksBad = dir.resolve("private-bad.key");
        Files.write(ksBad, List.of(lines.get(0), lines.get(1), new String(ct)));
        boolean ok7 = false;
        try { KeyManager.loadPrivateKey(ksBad, password); }
        catch (Exception e) { ok7 = true; }
        check("Tampered keystore is rejected", ok7);

        System.out.printf("%n%d/%d checks passed%n", passed, total);
        if (passed != total) System.exit(1);
    }
}
