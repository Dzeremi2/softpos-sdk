# Scope

The thesis covers the **payment transaction core** and its test
support. The following areas are explicitly out of scope.

| Area | Why out of scope |
|---|---|
| Cryptography, key management (ARQC, ARPC) | stays with the acquirer and certification modules; the core works only with a token and the authorization result |
| Live integration with an acquirer | requires a contract and an NDA |
| PCI MPoC certification | operational burden |
| Other platforms (iOS) | Kotlin does not compile natively to iOS |
| Emulation of cryptographic operations | would require key material |

## What this means for the code

- The core **must not** compute cryptograms or handle keys.
- Vendor-specific response codes do not appear in the core; the core has
  its own error model (see `05-error-model.md`) and translating vendor
  codes is the job of the port implementation (FR3).
- The repository does **not** contain an authorization implementation
  that actually calls an acquirer. The reference implementation is a
  mock (FR10).
- No third-party vendor code in the repository.
