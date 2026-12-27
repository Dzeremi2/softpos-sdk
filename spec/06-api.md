# Public API

Source: Chapter 3.5 and Figure 3.3 (`diagrams/sequence.puml`).

## Transaction entry points (FR7)

| type | method | follows |
|---|---|---|
| sale | `startSale(amount): Outcome<TransactionId>` | — |
| pre-authorization | `startPreAuth(amount): Outcome<TransactionId>` | — |
| capture | `capture(id, amount): Outcome<TransactionId>` | a pre-authorization |
| refund | `refund(id, amount): Outcome<TransactionId>` | a sale |
| reversal | `reverse(id): Outcome<TransactionId>` | any |

- The transaction type is given by the method called, not by a parameter.
- Every entry point starts a new transaction and returns its new
  identifier on success.
- The three follow-up types accept the identifier of the previous
  transaction as `reference`.
- Amounts are `Amount(minorUnits: Long)` in the smallest currency units
  (e.g. `Amount(25_000)` is 250.00 CZK).

## Runtime inputs

| method | when |
|---|---|
| `submitPin(pin): Outcome<Unit>` | only in state `AwaitingPin`, when a PIN is required |
| `cancel(): Outcome<Unit>` | only inside an active transaction (`ActiveTransaction`); moves to `Cancelled` |

A wrong PIN returns `Outcome.Failure(PinFailed)`, keeps the state value
`AwaitingPin` and does not emit a state-change notification. Calling
`submitPin` outside `AwaitingPin` is a programmer error
(`IllegalStateException`, see `05-error-model.md`).

`cancel()` is accepted in every inner state of `ActiveTransaction`; outside
it (in `Idle` or in a terminal state) it is a programmer error
(`IllegalStateException`). It ends the transaction in `Cancelled`.

## Observing state

- `onStateChanged(state)` — a single listener (FR1); the application
  receives state changes **as data**, not as a set of separate callbacks.
- The current state is readable at any time and without subscribing (FR6)
  through the `state` property.
- Threading model: the core is single-threaded and deterministic. Entry
  points and ports run synchronously on the caller's thread. The listener
  is invoked synchronously after the state is replaced and before the
  entry point returns; it has no return value, so the core never waits
  for a reply (the "asynchronous notification" of the thesis means a
  message without a response, not another thread or executor).
- The listener is called only when the **state value changes**; for
  example, a wrong PIN (`pinFailed`) keeps `AwaitingPin` and emits no
  notification.

## Listener

```kotlin
fun interface StateListener {
    fun onStateChanged(state: TransactionState)
}

var listener: StateListener?
```

One listener property per core. The event carries a state, not text or logic.

## Return values

```kotlin
sealed interface Outcome<out T> {
    data class Success<T>(val value: T) : Outcome<T>
    data class Failure(val error: TransactionError) : Outcome<Nothing>
}
```

- `Outcome` replaces `kotlin.Result`: errors are domain data
  (`TransactionError`), not `Throwable`. `Failure : Outcome<Nothing>` can
  be returned from any entry point or port.
- `Success(value)` — the command was executed and the state machine
  advanced as far as it could. For `start*` the value is the new
  `TransactionId`; for `submitPin` it is `Unit`.
- `Failure(error)` — a transaction error occurred during this call; the
  same error is carried by the resulting state (e.g. `Timeout` →
  `TechnicalError`, `CardRejected` → `Declined`).
- Wrong-state calls are programmer errors and fail fast with
  `IllegalStateException`; invalid arguments fail with
  `IllegalArgumentException`. They are not `TransactionError` values.

## Usage example

```kotlin
val core = SoftPosCore(nfc = MockNfcAdapter(), authorization = MockAuthorizationAdapter())
core.listener = StateListener { state -> println(state) }

when (val result = core.startSale(amount = Amount(25_000))) {
    is Outcome.Success -> println("started ${result.value}")
    is Outcome.Failure -> println(result.error)
}
core.submitPin("1234")                        // only when AwaitingPin arrives
```

## Mocks

- `MockNfcAdapter(result: Outcome<CardData>)` — simulates card reading
  (FR5). Its default result is a successful read of a card with
  `pinRequired = false`; scenarios are configured through the result
  (`CardData` with `pinRequired = true`, or a `Timeout` /
  `CommunicationError` failure).
- `MockAuthorizationAdapter(result: Outcome<AuthorizationDecision>)` —
  simulates the decision and its reason (FR10). Its default result is
  `Outcome.Success(AuthorizationDecision.Approved)`; a declined decision
  carries an error from the model (e.g. `CardRejected`, or `PinFailed`
  for a wrong PIN).
