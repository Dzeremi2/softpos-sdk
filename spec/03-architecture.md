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
    fun readCard(): Outcome<CardData>
}

interface AuthorizationPort {
    fun authorize(request: AuthorizationRequest): Outcome<AuthorizationDecision>
}

data class AuthorizationRequest(
    val amount: Amount?,            // null for reversal: the acquirer resolves the held amount
    val cardData: CardData?,        // null for follow-up types
    val pin: String?,               // null when no PIN was required
    val reference: TransactionId?,  // original transaction for follow-up types
)

sealed interface AuthorizationDecision {
    data object Approved : AuthorizationDecision
    data class Declined(val error: TransactionError) : AuthorizationDecision
}
```

- `CardData` is an immutable value object carrying the card token and the
  `pinRequired: Boolean` fact. The adapter supplies the fact; the core owns
  the guard and the transition (FR9: no EMV/CVM logic in the core).
- `readCard()` is called by the core in state `AwaitingCard`; the result
  is card data or a transaction error (`Timeout`, `CommunicationError`).
- `authorize(request)` is called when the transaction enters `OnlineAuth`.
  `pin` is `null` when no PIN was required. For sale and pre-authorization
  `reference` is `null`; for follow-up types `cardData`, `pin` and
  `reference` are set as described in `07-transaction-types.md`.
- `Approved` moves the transaction to `Approved`. `Declined` carries a
  `TransactionError` from the model and moves to `Declined`. A technical
  error is returned as `Outcome.Failure` and moves to `TechnicalError`.
- An error from a port is translated into the core's error model (FR3),
  not into a foreign exception.

The exact result types `Outcome<CardData>` and
`Outcome<AuthorizationDecision>` are described in `06-api.md`.

## Core state

The core is **stateless between transactions**. It keeps only the current
`TransactionState`; it does not store card data or a registry of finished
transactions. Follow-up transactions carry the identifier of the previous
transaction only as a reference to the authorization adapter. Whether the
referenced transaction exists is verified by the acquirer/issuer through
`AuthorizationPort`, not by the core; an unknown reference is declined
through the normal decision path (`Declined` with `CardRejected`).

## Dependency injection

```kotlin
val core = SoftPosCore(nfc = MockNfcAdapter(), authorization = MockAuthorizationAdapter())
```

- The core receives all dependencies through its constructor.
- The core must not instantiate `MockNfcAdapter` or any other implementation.
- Adding another port implementation must not change core code (NFR11).

## Packages

Group and package prefix: `io.github.dzeremi2.softpos`.

- `core` — `io.github.dzeremi2.softpos.core`, `.core.state`, `.core.error`, `.core.port`
- `nfc-mock` — `io.github.dzeremi2.softpos.nfc.mock`
- `auth-mock` — `io.github.dzeremi2.softpos.auth.mock`
- `sample` — `io.github.dzeremi2.softpos.sample`

## What the core does not solve

Cryptography, keys, calling the acquirer, certification, iOS, emulation
of cryptograms — see `01-scope.md`. The core works with a token and the
authorization result.
