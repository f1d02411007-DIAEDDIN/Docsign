# Final Project Design — Digital Document Signing & Verification Tool

**Course:** Cryptography dan Keamanan Data (MKL1304132)
**Student:** DIAEEDIN R. M. ABUMATTAR — NIM F1D02411007 — Class A
**Topic chosen:** Digital Document Signing (from the RTM suggested topics list)
**Deadline:** Thursday, 24 December 2026, 23:59 WITA (Berajah: repository link + paper PDF)
**Lecturers:** Heri Wijayanto · Ahmad Zafrullah Mardiansyah

---

## 1. Project overview

**Working title:** DocSign — a desktop application for digitally signing documents and verifying their authenticity and integrity.

**Security need.** Documents exchanged digitally (certificates, letters, reports) can be modified or forged without leaving visible traces. A recipient has no reliable way to know (a) who actually produced a document, or (b) whether it changed after it was signed. DocSign solves this with public-key digital signatures: the signer signs a document with a private key, and anyone holding the signer's public key can verify that the document is authentic and untouched.

**Scope (in):** key generation and protected storage, signing any file, verification with clear valid/invalid results, public-key export and fingerprint sharing, test evidence, performance measurements.
**Scope (out):** no central PKI or certificate authority, no trusted timestamping server, no network transmission — trust in a public key is established out of band by comparing its fingerprint (stated honestly as a limitation in the paper).

## 2. Cryptographic mechanisms (≥ 3, as required)

| # | Purpose | Algorithm | Parameters |
|---|---------|-----------|------------|
| 1 | Digital signature | RSA-PSS (RSASSA-PSS) | 3072-bit key, SHA-256, MGF1-SHA-256, salt length 32, trailer field 1 |
| 2 | Document digest / fingerprint | SHA-256 | Applied to the document bytes and to the public key (fingerprint) |
| 3 | Private-key protection at rest | AES-GCM encryption | 256-bit key, random 12-byte nonce per encryption, 128-bit tag |
| 4 | Password → key derivation | PBKDF2-HMAC-SHA256 | 210,000 iterations, random 16-byte salt |

All primitives come from the standard Java Cryptography Architecture (JCA, `java.security` / `javax.crypto`) — a trusted, audited library; no hand-rolled cryptography. RC4 and classical ciphers are not used (educational only per RTM).

## 3. Threat model

**Assets:** the signer's private key; the integrity and authenticity of signed documents; the binding between a signature and its document.

| Threat | Mitigation in design |
|--------|----------------------|
| Document tampered with after signing | Signature covers the SHA-256 digest of the exact bytes; any change makes verification fail |
| Forged signature (attacker has no private key) | RSA-PSS is existentially unforgeable under chosen-message attack; forging is computationally infeasible |
| Signature copied onto a different document | Signature is computed over that document's digest only — it will not verify for any other file |
| Private key file stolen | Private key is stored only AES-GCM-encrypted under a PBKDF2-derived key; the file alone is useless without the password |
| Wrong / substituted public key at verification | Public key fingerprint (SHA-256, shown as grouped hex) lets the recipient confirm the key out of band before trusting a result |
| Weak password for key protection | Minimum-length check + high PBKDF2 iteration count slows brute force; stated as a residual limitation |

**Limitations (stated in the paper):** self-managed keys (no CA), so identity binding relies on fingerprint comparison; no trusted timestamp, so the signing time is the local system time recorded in the signature metadata; password strength is the user's responsibility.

## 4. Key management

- **Generation:** RSA 3072-bit key pair via `KeyPairGenerator`, seeded by `SecureRandom`.
- **Storage:** private key serialized (PKCS#8), then AES-GCM-encrypted with the PBKDF2-derived key; stored in a local keystore file together with salt + nonce. Public key stored in plain form (X.509) — it is not secret.
- **Export / import:** public key exportable as a file so verifiers can import it; fingerprint displayed in the UI and in the export.
- **Lifecycle:** one active key pair per user profile in v1; regeneration overwrites after confirmation. Key compromise / revocation handling is discussed as future work in the paper.

## 5. Functional features

1. **Create keys** — set a password, generate the key pair, show the public-key fingerprint.
2. **Sign document** — pick any file → app shows its SHA-256 digest → sign → produces a signature package: `document.sig` (Base64 signature) + `document.sig.json` metadata (file name, SHA-256 digest, algorithm, signer fingerprint, signing time).
3. **Verify document** — pick the document, its signature package, and the signer's public key → result screen: **VALID** (with signer fingerprint and signing time) or **INVALID** with the reason (document modified / signature corrupted / wrong key).
4. **Key tools** — export public key, view fingerprint, change key password (re-encryption).
5. Long operations (key generation, large-file hashing) run off the Swing event thread with a busy indicator, following the background-thread → `invokeLater` pattern.

## 6. Architecture

Layered design, UI separated from cryptographic logic (same separation principle as the DAO pattern):

```
DocSign/
├── src/main/java/com/hosny/docsign/
│   ├── ui/         MainFrame.java, SignPanel.java, VerifyPanel.java, KeyPanel.java
│   ├── service/    SigningService.java, KeyService.java
│   ├── crypto/     KeyManager.java, DocumentSigner.java, DocumentVerifier.java, HashUtil.java
│   └── model/      SignaturePackage.java, VerificationResult.java
├── src/test/java/com/hosny/docsign/   (JUnit tests)
├── docs/           design.md, user-guide.md
├── README.md
└── pom.xml (or build.gradle) — Java 21, JUnit 5 only; crypto from the JDK
```

Data flow for signing: `File → SHA-256 digest → RSA-PSS sign(digest) → .sig + metadata JSON`.
Data flow for verification: `File → SHA-256 digest → RSA-PSS verify(signature, digest, public key) → VALID / INVALID`.

## 7. Testing plan (evidence goes into the repo + paper results table)

**Functional tests**
- Sign a document, verify it → VALID.
- Round-trip with different file types (PDF, TXT, PNG) and sizes.

**Security (negative) tests — required, or the testing score collapses**
- Flip one byte in the signed document → INVALID.
- Verify document A with document B's signature → INVALID.
- Verify with a different public key → INVALID.
- Corrupt one character of the Base64 signature → INVALID.
- Open the keystore with a wrong password → decryption fails cleanly.
- Tamper with the encrypted keystore file → GCM tag check fails, access refused.

**Performance tests (for the paper's results table)**
- Signing and verification time vs. file size (1 KB / 1 MB / 10 MB / 50 MB), averaged over repeated runs.
- Key-generation time for RSA 2048 vs 3072 vs 4096 (parameter justification).

## 8. Paper plan (4 pages, IEEE two-column, English — file: FinalProject_F1D02411007.pdf)

| Page | Content |
|------|---------|
| 1 | Title, abstract (150–200 words), 3–5 keywords, I. Introduction (problem, objectives), II. Related Work (≥ 8 references across the paper) |
| 2 | III. Methodology — threat model, algorithm selection & parameters, key management, architecture diagram (Figure 1) |
| 3 | IV. Results & Discussion — functional test outcomes, negative-test table, performance table (Table I/II) |
| 4 | Results discussion (cont.), limitations, V. Conclusion, References, repository link |

## 9. Requirement checklist (from the RTM instruction file)

| RTM requirement | Where it is satisfied |
|---|---|
| Working prototype addressing a specific security need | DocSign app (§1, §5) |
| ≥ 3 cryptographic mechanisms | RSA-PSS, SHA-256, AES-GCM, PBKDF2 (§2) |
| Trusted libraries only, no hand-rolled crypto | JCA standard library (§2) |
| Threat model explained | §3 (→ paper §III) |
| Key management explained | §4 (→ paper §III) |
| Limitations stated | §3, paper discussion |
| Repository: code + README + usage guide + dependencies + tests & evidence | §6 structure, §7 tests |
| Paper: 4 pp IEEE, abstract 150–200 w, 3–5 keywords, ≥ 8 refs, architecture diagram, results table, repo link | §8 |
| AI use disclosed | Line added to README |
| Submission: repo link + PDF via Berajah by 24 Dec 23:59 | §10 timeline |

## 10. Timeline to 24 December

| Dates | Work |
|---|---|
| 5–6 Dec | Topic chosen ✔ (Digital Document Signing); this design |
| 7–8 Dec | Design finalised (shortened — UCAS midterms 9–10 Dec) |
| 11–15 Dec | Implementation: crypto core → services → Swing UI |
| 16–19 Dec | All tests incl. negative tests, performance runs, README + user guide |
| 20–23 Dec | Paper writing (4 pp IEEE), final checks |
| 24 Dec | Submit repo link + FinalProject_F1D02411007.pdf on Berajah before 23:59 |
