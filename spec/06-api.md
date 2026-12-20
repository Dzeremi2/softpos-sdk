# Public API

Source: Chapter 3.5 and Figure 3.3 (`diagrams/sequence.puml`).

## Transaction entry points (FR7)

| type | method | follows |
|---|---|---|
| sale | `startSale(amount)` | — |
| pre-authorization | `startPreAuth(amount)` | — |
| capture | `capture(id, amount)` | a pre-authorization |
| refund | `refund(id, amount)` | a sale |
| reversal | `reverse(id)` | any |

- The transaction type is given by the method called, not by a parameter.
- The three follow-up types accept the identifier of the previous transaction.

## Runtime inputs

| method | when |
|---|---|
| `submitPin(pin)` | only in state `AwaitingPin`, when a PIN is required |

## Observing state

- `onStateChanged(state)` — a single listener (FR1); the application
  receives state changes **as data**, not as a set of separate callbacks.
- Notifications are **asynchronous**: the application does not wait for
  them, it only receives the state-change information.
- The current state is readable at any time and without subscribing (FR6):
  a `state` property or `currentState()`.

## Listener

```kotlin
fun interface StateListener {
    fun onStateChanged(state: TransactionState)
}
```

One listener per core. The event carries a state, not text or logic.

## Return values

`TODO` — unify: either `Result<T, TransactionError>` or a custom `sealed`
result. NFR3 applies (the error is in the return type). Decide before the
first implementation, because the entry-point signatures depend on it.

## Usage example

```kotlin
val core = SoftPosCore(nfc = MockNfcAdapter(), authorization = MockAuthorizationAdapter())
core.listener = { state -> println(state) }

core.startSale(amount = 250_00)               // CZK in minor units? see 09-open-questions
core.submitPin("1234")                        // only when AwaitingPin arrives
```

## Mocks

- `MockNfcAdapter` — simulates card reading (FR5); the scenario (card
  accepted / declined) is a matter of mock configuration (`TODO` — see 09).
- `MockAuthorizationAdapter` — simulates the decision and its reason (FR10).
