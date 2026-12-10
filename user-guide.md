# DocSign — User Guide

## 1. Creating your keys (once)

1. Start DocSign (`./run.sh`) and open the **1. Keys** tab.
2. Type a password of at least 8 characters and confirm it. This password protects your private key — if you forget it, the key cannot be recovered.
3. Click **Generate key pair**. DocSign creates a 3072-bit RSA key pair and stores:
   - `~/DocSign/keys/private.key` — your private key, **encrypted** with your password. Never share this file.
   - `~/DocSign/keys/public.pub` — your public key. Share this file freely with anyone who will verify your documents.
4. The tab shows your **public key fingerprint**. Give it to your recipients through a separate channel (in person, by phone, …) so they can confirm they hold *your* key and not a substituted one.

Generating keys again replaces the old pair; documents signed with the old key will not verify against the new public key.

## 2. Signing a document

1. Open the **2. Sign** tab and click **Browse…** to choose the document. Its SHA-256 digest is computed and shown — this digest is what your signature protects.
2. Enter your key password and click **Sign document**.
3. Two files appear next to the document:
   - `<name>.sig` — the signature itself.
   - `<name>.sig.json` — metadata (file name, digest, algorithm, your fingerprint, signing time).
4. Send all three files together: the document, the `.sig`, and the `.sig.json`. The original document is not modified in any way.

## 3. Verifying a document you received

1. Ask the signer for their `public.pub` file and their fingerprint (through a separate channel).
2. Open the **3. Verify** tab. Choose the document, its `.sig` file, and the signer's public key file.
3. Click **Verify**:
   - **VALID ✓** — the document was signed by the holder of that public key and has not changed since signing. Check that the displayed fingerprint matches the one the signer gave you, and note the signing time.
   - **INVALID ✗** — something is wrong: the document was modified, the signature belongs to a different document, the signature is corrupted, or the public key is not the signer's. The panel explains which check failed. **Do not trust the document.**
   - **ERROR** — a file could not be read (missing `.sig.json`, wrong file format, …).

## 4. Troubleshooting

| Problem | Cause / fix |
|---|---|
| "Could not sign. Check the key password." | The password does not match the one used when the keys were created. |
| Verification says the digest does not match | The document changed after signing, or the `.sig` belongs to another document. Ask the signer to re-send all three files. |
| Verification says the fingerprint does not match | The public key file is not the signer's. Get the genuine `public.pub` and compare fingerprints out of band. |
| No keys found | Create keys first (Keys tab), or check that `~/DocSign/keys/` still exists. |
