# softpos-sdk

Open-source core for handling payment transactions on SoftPOS devices
(Kotlin, Android-ready). The library is not a terminal application: it is
a library the application calls and which decides the transaction flow
itself.

Status: **reference implementation** — core, mock adapters, sample
application and tests are implemented. Design decisions are recorded in
[`spec/09-open-questions.md`](spec/09-open-questions.md).

## What the library is

- A state machine of one payment transaction with a closed set of states.
- A single error model (`code`, `severity`, `recovery`) instead of the
  response codes of a particular card scheme.
- Interfaces for NFC (`NfcPort`) and for authorization
  (`AuthorizationPort`); their implementations are supplied by the
  application.

## What the library is not

- **It does no cryptography and no key management.** Cryptograms (ARQC,
  ARPC) are produced by the acquirer and by certification modules.
- **It does not call the acquirer.** The decision comes from an
  implementation of `AuthorizationPort`; the repository ships only a mock.
- **It is not PCI MPoC certified.**

The full list of limits is in [`spec/01-scope.md`](spec/01-scope.md).

## Modules

| module | content |
|---|---|
| `core` | state machine, error model, ports — pure Kotlin, no Android |
| `nfc-mock` | `MockNfcAdapter` — simulated card reading |
| `auth-mock` | `MockAuthorizationAdapter` — simulated payment decision |
| `sample` | sample application that uses the core |

## Usage

```kotlin
val core = SoftPosCore(
    nfc = MockNfcAdapter(),
    authorization = MockAuthorizationAdapter(),
)
core.listener = StateListener { state -> println(state) }

when (val result = core.startSale(Amount(25_000))) {
    is Outcome.Success -> println("Transaction ${result.value.value}")
    is Outcome.Failure -> println("Error ${result.error.code}")
}
```

Replace the mocks with application-supplied implementations of `NfcPort`
and `AuthorizationPort` for a real integration. The sample application in
`sample` shows the full flow, including the PIN branch.

## Build

```bash
./gradlew build          # compile + tests
./gradlew detekt         # static analysis
./gradlew dokkaGenerate  # API documentation (HTML)
```

The project targets JVM 17; the JDK 17 toolchain is resolved automatically
(foojay). CI runs Gradle on JDK 21.

## Documentation

The implementation specification lives in [`spec/`](spec/) — it is
derived from the bachelor's thesis and is the source of truth for the code.

## Publishing

The library modules (`core`, `nfc-mock`, `auth-mock`) are configured for
Maven Central under group `io.github.dzeremi2.softpos` with `maven-publish`,
GPG signing and POM metadata. The manual **Publish** GitHub Actions workflow
uses these repository secrets:

- `MAVEN_CENTRAL_USERNAME` and `MAVEN_CENTRAL_PASSWORD` — Central Portal
  user token credentials;
- `SIGNING_KEY` — ASCII-armored GPG private key;
- `SIGNING_PASSWORD` — passphrase of the GPG key.

The Central Portal namespace defaults to `io.github.dzeremi2` and can be
overridden with the repository variable `MAVEN_CENTRAL_NAMESPACE`.

## Licence

Apache License 2.0 — see [`LICENSE`](LICENSE).
