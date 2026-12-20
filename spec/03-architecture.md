# Architecture

## Principle

The architecture follows ports and adapters (hexagonal architecture).
The core knows only interfaces (**ports**); concrete implementations
(**adapters**) live outside the core and are passed to it when the core
instance is created (dependency injection). The core **never** chooses an
implementation itself — that is a defect, not an option.

## Modules

```
core            pure Kotlin: states, errors, ports, transaction execution
nfc-mock        MockNfcAdapter            implements NfcPort
auth-mock       MockAuthorizationAdapter  implements AuthorizationPort
nfc-android     Android adapter           implements NfcPort   (TODO — see 09)
sample          sample application (mock), plays the "Application" role of Figure 3.1
```

## Dependencies

| from → to | relation | note |
|---|---|---|
| `sample` → `core` | dependency (use) | the application uses the core |
| `core` → `NfcPort` | dependency | the core knows only the interface |
| `core` → `AuthorizationPort` | dependency | same |
| `nfc-mock` → `NfcPort` | realization | the mock provides the interface |
| `auth-mock` → `AuthorizationPort` | realization | the mock provides the interface |
| `core` → any adapter | **forbidden** | the only allowed dependency of the core is the Kotlin standard library (NFR2) |

Compile direction: `sample` sees `core` and the adapters; `core` sees
neither `sample` nor `nfc-mock` nor `auth-mock`.

## Ports

```kotlin
interface NfcPort {
    fun readCard(): CardReadResult          // card data, or an error (NFR3)
}

interface AuthorizationPort {
    fun authorize(amount: Amount, cardData: CardData, pin: String?):
        AuthorizationResult
}
```

- `readCard()` is called by the core in state `AwaitingCard`; the result
  is card data (`cardData`) or an error.
- `authorize(amount, cardData, pin)` is called around the transition to
  `OnlineAuth`. When no PIN was required, `pin` is `null`. The result is
  a decision (`authorizationResult`) or an error.
- An error from a port is translated into the core's error model (FR3),
  not into a foreign exception.

The signatures above are the binding minimum; the exact result types
`CardReadResult` / `AuthorizationResult` are described in `06-api.md`.

## Dependency injection

```kotlin
val core = SoftPosCore(nfc = MockNfcAdapter(), authorization = MockAuthorizationAdapter())
```

- The core receives all dependencies through its constructor.
- The core must not instantiate `MockNfcAdapter` or any other implementation.
- Adding another port implementation must not change core code (NFR11).

## Packages

`TODO` — proposal: `cz.dzeremi.softpos.core`, `.core.state`, `.core.error`,
`.core.port`, `cz.dzeremi.softpos.nfc.mock`, `.sample`. Depends on the
chosen groupId (see `09-open-questions.md`).

## What the core does not solve

Cryptography, keys, calling the acquirer, certification, iOS, emulation
of cryptograms — see `01-scope.md`. The core works with a token and the
authorization result.
