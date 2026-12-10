# DocSign — Digital Document Signing & Verification

A Java desktop application for **digitally signing documents** and **verifying their authenticity and integrity**, built for the Cryptography and Keamanan Data (MKL1304132) final project, Universitas Mataram.

A document that exists only as a file can be copied perfectly and modified silently. DocSign solves this with public-key digital signatures: the signer signs a document with a private key, and anyone holding the signer's public key can verify that the document is authentic and untouched.

![DocSign main window](screenshot.png)

## Features

- **Key generation** — RSA 3072-bit key pairs; the private key is stored **only in encrypted form**.
- **Sign any file** — produces a detached signature package (`.sig` + `.sig.json` metadata) next to the document; the original file is never modified.
- **Verify** — clear **VALID / INVALID** result with the reason, the signer's public-key fingerprint, and the signing time.
- **Fingerprint-based key identification** — SHA-256 fingerprint of the public key, displayed grouped for out-of-band comparison.
- Long operations (key generation, hashing large files) run on background threads so the UI never freezes.

## Cryptographic mechanisms

| Purpose | Algorithm | Parameters |
|---|---|---|
| Digital signature | RSASSA-PSS | 3072-bit RSA, SHA-256, MGF1-SHA-256, salt 32 |
| Document digest / key fingerprint | SHA-256 | FIPS 180-4 |
| Private-key protection at rest | AES-GCM | 256-bit key, random 12-byte nonce, 128-bit tag |
| Password key derivation | PBKDF2-HMAC-SHA256 | 210,000 iterations, random 16-byte salt |

All primitives come from the **Java Cryptography Architecture (JCA)** — no hand-rolled cryptography, and no dependencies beyond the JDK.

## Architecture

Layered design; the crypto core is fully separated from the UI (the same code drives the GUI, the tests, and the benchmark):

```
src/main/java/com/hosny/docsign/
├── DocSignApp.java            entry point
├── ui/                        MainFrame, KeyPanel, SignPanel, VerifyPanel (Swing)
├── service/                   KeyService, SigningService
├── crypto/                    KeyManager, DocumentSigner, DocumentVerifier, HashUtil
└── model/                     SignaturePackage, VerificationResult
src/test/java/com/hosny/docsign/DocSignTest.java   security & functional tests
tools/DocSignBench.java                            performance benchmark
```

## Requirements

- **JDK 21** (or newer). Nothing else — no external libraries.

## Build & run

```bash
./build.sh                     # compiles everything into classes/
./run.sh                       # starts the desktop application

# tests (7 security/functional checks)
java -cp classes com.hosny.docsign.DocSignTest

# benchmark (key generation + sign/verify latency by document size)
java -cp classes com.hosny.docsign.DocSignBench
```

On Windows, run the same `javac`/`java` commands from `build.sh` in a terminal, or open the project in any Java IDE.

## How to use

1. **Keys tab** — choose a password (min. 8 characters) and click *Generate key pair*. Your keys are stored in `~/DocSign/keys/` (`private.key` encrypted, `public.pub` shareable). Note your **public key fingerprint**.
2. **Sign tab** — pick a document, enter your key password, click *Sign document*. Send the document **together with** its `.sig` and `.sig.json` files.
3. **Verify tab** — pick a received document, its `.sig` file, and the signer's `public.pub`. Compare the fingerprint with the one the signer told you, then click *Verify*.

Full walkthrough: [docs/user-guide.md](docs/user-guide.md) · Design notes: [docs/design.md](docs/design.md)

## Security notes

- Any change to a signed document — even one byte — makes verification fail.
- A signature cannot be moved to another document, and verification under a wrong public key is rejected.
- A wrong keystore password or a tampered keystore file fails the AES-GCM tag check; no key material is released.
- **Limitations:** keys are self-managed (no certificate authority), so identity binding relies on comparing the fingerprint out of band; the signing time is the local system time (no trusted timestamping).

Test evidence and benchmark output are kept in [results/](results/). The accompanying paper (4 pages, IEEE format) reports the full methodology and results.

## Author

Diaeedin R. M. Abumattar — F1D02411007 — Informatics Engineering, Universitas Mataram.

*Disclosure: AI assistance was used during development of this project, as permitted by the course instructions.*
