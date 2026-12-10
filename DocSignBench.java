package com.hosny.docsign;

import com.hosny.docsign.crypto.DocumentSigner;
import com.hosny.docsign.crypto.DocumentVerifier;
import com.hosny.docsign.crypto.KeyManager;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.KeyPair;
import java.util.Arrays;
import java.util.Random;

/**
 * Performance benchmark used for the paper's results.
 * For each document size: warmup operations run untimed, then signing and
 * verification are timed individually with System.nanoTime() over five
 * repetitions; the reported figure is the median. Key generation is timed
 * the same way for 2048 / 3072 / 4096-bit keys.
 * Run:  java -cp classes com.hosny.docsign.DocSignBench
 */
public class DocSignBench {

    private static long median(long[] v) {
        long[] s = v.clone(); Arrays.sort(s); return s[s.length / 2];
    }

    public static void main(String[] args) throws Exception {
        Path dir = Files.createTempDirectory("docsign-bench");
        Random rnd = new Random(42);
        KeyPair kp = KeyManager.generateKeyPair(3072);

        for (int bits : new int[]{2048, 3072, 4096}) {
            long[] times = new long[5];
            for (int i = 0; i < 5; i++) {
                long s = System.nanoTime();
                KeyManager.generateKeyPair(bits);
                times[i] = System.nanoTime() - s;
            }
            System.out.printf("KEYGEN bits=%d median_ms=%.1f%n", bits, median(times) / 1e6);
        }

        long[] sizes = {1_024, 100_000, 1_048_576, 10_485_760, 52_428_800};
        String[] labels = {"1 KB", "100 KB", "1 MB", "10 MB", "50 MB"};
        for (int si = 0; si < sizes.length; si++) {
            Path f = dir.resolve("bench" + si + ".bin");
            byte[] data = new byte[(int) sizes[si]]; rnd.nextBytes(data);
            Files.write(f, data);
            for (int w = 0; w < 3; w++) {
                byte[] s = DocumentSigner.sign(f, kp.getPrivate());
                DocumentVerifier.verify(f, s, kp.getPublic());
            }
            long[] signT = new long[5], verifyT = new long[5];
            for (int i = 0; i < 5; i++) {
                long s0 = System.nanoTime();
                byte[] s = DocumentSigner.sign(f, kp.getPrivate());
                signT[i] = System.nanoTime() - s0;
                long v0 = System.nanoTime();
                DocumentVerifier.verify(f, s, kp.getPublic());
                verifyT[i] = System.nanoTime() - v0;
            }
            System.out.printf("BENCH size=%s sign_ms=%.3f verify_ms=%.3f%n",
                    labels[si], median(signT) / 1e6, median(verifyT) / 1e6);
        }
        System.out.println("DONE");
    }
}
