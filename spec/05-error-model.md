# Error model

Source: Chapter 3.4 and Table 3.3.

## Shape

Errors are a **closed hierarchy** (FR3). Every instance carries:

| attribute | type | meaning |
|---|---|---|
| `code` | value of the concrete error class | kind of error |
| `severity` | `Warning` / `Error` / `Critical` | severity |
| `recovery` | `retry` / `newTransaction` / `callIssuer` | recommendation for the application (FR8) |

Base class: `TransactionError`. Subclasses have their own `code` and
their own `severity` and `recovery` values.

## Value semantics

- `Warning` — the error can be fixed on the operator's side.
- `Error` — an expected decision that ends the transaction.
- `Critical` — a failure of the technical background, needs an
  administrator.
- `retry` — repeat the same action within the **running** transaction.
- `newTransaction` — end the transaction and start the next attempt as a
  **new** transaction.
- `callIssuer` — end the transaction and tell the customer to contact the
  card issuer.

`recovery` is a **recommendation to the application, not a state-machine
transition**. The core never retries by itself. Inside a transaction only
PIN entry is repeated (`pinFailed`); after a finished transaction the next
attempt is a new transaction with its own identifier.

## Concrete errors

| error | meaning | `severity` | state where the transaction continues / ends | `recovery` |
|---|---|---|---|---|
| `PinFailed` | wrong PIN entered | `Warning` | `AwaitingPin` | `retry` |
| `CardRejected` | the issuer declined the transaction | `Error` | `Declined` | `newTransaction` |
| `InsufficientFunds` | not enough funds on the card | `Error` | `Declined` | `newTransaction` |
| `CardBlocked` | the card is blocked | `Error` | `Declined` | `callIssuer` |
| `Timeout` | time limit exceeded | `Critical` | `TechnicalError` | `retry` |
| `CommunicationError` | connection to the acquirer failed | `Critical` | `TechnicalError` | `retry` |

`CardRejected` vs. `CardBlocked`: both end in `Declined`, they differ in
the recommendation. For a declined card "try another card" applies; a
blocked card must not be used again and the customer should call the bank.

## Errors as values (NFR3)

- A transaction error is **never** returned as an exception, but in the
  return type `Outcome<T>` (see `06-api.md`).
- This holds for all public entry points of the core and for the ports.
- Validation of API contract violations (e.g. `submitPin` outside
  `AwaitingPin`, invalid arguments) is **not** a transaction error and has
  no entry in the error table. It is a programmer error and fails fast:
  wrong state → `IllegalStateException`, invalid argument →
  `IllegalArgumentException`. These exceptions are not part of
  `TransactionError` and do not change the state.

## Mapping

- `AuthorizationPort.authorize(request)` returns an
  `Outcome<AuthorizationDecision>`:
  - `Outcome.Success(Approved)` → state `Approved`;
  - `Outcome.Success(Declined(PinFailed))` from `submitPin` → the
    transaction stays in `AwaitingPin`, no state-change notification is
    emitted and `submitPin` returns `Outcome.Failure(PinFailed)`; the
    application decides how many PIN attempts to allow;
  - `Outcome.Success(Declined(error))` (any other error) → state
    `Declined` carrying that error from this model (FR3);
  - `Outcome.Failure(error)` (technical failure) → state `TechnicalError`.
- `NfcPort.readCard()` can fail technically → `TechnicalError`
  (`Timeout`, or `CommunicationError`).
- An unknown or invalid reference identifier for a follow-up transaction
  is not a library error: the acquirer/issuer declines it through the
  normal decision path, and the core reports `Declined` with `CardRejected`.
- Vendor response codes are mapped **in the adapter**, not in the core.
