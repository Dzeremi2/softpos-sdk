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

- An error is **never** returned as an exception, but in the return type
  (e.g. `Result<T, TransactionError>` or a custom sealed result).
- This holds for all public entry points of the core and for the ports.

## Mapping

- `AuthorizationPort.authorize()` returns either a decision (approved /
  declined) or an error; the core derives the state (`Approved` /
  `Declined`) from the result and attaches an error from this model (FR3).
- `NfcPort.readCard()` can fail technically → `TechnicalError`
  (`Timeout`, or `CommunicationError`).
- Vendor response codes are mapped **in the adapter**, not in the core.
