# State machine

Source: Chapter 3.3 and Figure 3.2 (`diagrams/states.puml`).

## Structure

`ActiveTransaction` is a **composite state**: it contains the payment
flow. The terminal states sit **outside** it.

```
[*] --> Idle
Idle --> ActiveTransaction : start

ActiveTransaction {
    [*] --> AwaitingCard
    AwaitingCard --> CardDetected : cardRead
    CardDetected --> PinDecision
    PinDecision --> AwaitingPin  : [pinRequired]
    PinDecision --> OnlineAuth   : [else]
    AwaitingPin --> AwaitingPin  : pinFailed
    AwaitingPin --> OnlineAuth   : pinSubmitted
}

OnlineAuth --> Approved : approved
OnlineAuth --> Declined : declined
ActiveTransaction --> Cancelled : cancel
ActiveTransaction --> TechnicalError : technicalFailure

Approved, Declined, Cancelled, TechnicalError --> [*]
```

The diagram shows the inner entry state for sale and pre-authorization
(`AwaitingCard`). Capture, refund and reversal enter `ActiveTransaction`
directly in `OnlineAuth` — see `07-transaction-types.md`.

## States (9)

| state | meaning |
|---|---|
| `Idle` | no transaction in progress; the core waits for input |
| `AwaitingCard` | transaction started, waiting for a card to be presented |
| `CardDetected` | card read; holder-verification data available |
| `AwaitingPin` | PIN entry in progress |
| `OnlineAuth` | the core waits for the acquirer's decision (via `AuthorizationPort`) |
| `Approved` | approved (for a sale the money goes to the merchant, for a pre-authorization it is only held) |
| `Declined` | declined; the state carries a reason from the error model |
| `TechnicalError` | technical failure (timeout, unavailability); carries a code from the error model |
| `Cancelled` | cancelled by the user or the card issuer |

## Events

| event | from → to | raised by |
|---|---|---|
| `start` | `Idle` → `ActiveTransaction` | the application (entry point per transaction type) |
| `cardRead` | `AwaitingCard` → `CardDetected` | result of `NfcPort.readCard()` |
| `[pinRequired]` | `PinDecision` → `AwaitingPin` | guard after card read |
| `[else]` | `PinDecision` → `OnlineAuth` | guard, PIN not required |
| `pinFailed` | `AwaitingPin` → `AwaitingPin` | `submitPin`; the authorization result is `PinFailed` |
| `pinSubmitted` | `AwaitingPin` → `OnlineAuth` | the application (`submitPin`) |
| `approved` | `OnlineAuth` → `Approved` | `AuthorizationPort.authorize()` |
| `declined` | `OnlineAuth` → `Declined` | `AuthorizationPort.authorize()` |
| `cancel` | `ActiveTransaction` → `Cancelled` | the application |
| `technicalFailure` | `ActiveTransaction` → `TechnicalError` | anywhere inside the composite state |

`cancel` and `technicalFailure` leave the **boundary of the composite
state** — they apply from every inner state, not just one.

## Rules

- Terminal states (`Approved`, `Declined`, `Cancelled`, `TechnicalError`)
  have no outgoing edge. Another attempt is a **new transaction**.
- A terminal state ends the transaction; its value stays as the current
  state (FR6) until the next transaction starts. `start*` starts a **new
  run** of the machine and is allowed from `Idle` and from any terminal
  state; it replaces the state with the initial state of the new
  transaction (see `07-transaction-types.md`). It is not a transition of
  the finished transaction.
- `start*` while a transaction is in progress (`ActiveTransaction`) is a
  programmer error (`IllegalStateException`).
- `pinFailed` does not end the transaction; the number of attempts is the
  application's business (the core only reports `PinFailed`). The state
  value does not change, so no state-change notification is emitted
  (see `06-api.md`); the error is returned from `submitPin`.
- A transition is possible only when an edge exists for the current state
  and event; otherwise the event does not change the transaction and is a
  programmer error (`IllegalStateException`, see `05-error-model.md`).
- States are immutable values (NFR4); the core holds a reference to the
  current state and replaces it on a transition (in code a `sealed class`
  / `sealed interface` + `when` without `else`).
- Both the set of states and the set of events are closed (FR2): the
  `when` must be exhaustive or it will not compile.

## The no-PIN path

When `[pinRequired]` does not hold, the machine goes from the decision
node straight to `OnlineAuth`; `AwaitingPin` is never visited and
`submitPin()` is not called (an `opt` fragment in the sequence diagram).
