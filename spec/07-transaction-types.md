# Transaction types

Source: Chapter 3.3, Table 3.2.

| type | entry point | money flow | follows |
|---|---|---|---|
| sale | `startSale(amount)` | money goes to the merchant | — |
| pre-authorization | `startPreAuth(amount)` | the amount is only held on the card | — |
| capture | `capture(id, amount)` | the held amount is transferred to the merchant | a pre-authorization |
| refund | `refund(id, amount)` | money returns to the customer | a sale |
| reversal | `reverse(id)` | the held amount is released | any |

## What this means for the model

- Sale and pre-authorization **start with reading the card** → they walk
  the whole state machine (from `AwaitingCard`).
- Capture, refund and reversal **do not start with reading the card** —
  they follow an existing transaction, hence they require its identifier.
- The common part of the flow is shared (`OnlineAuth` and the terminal
  states); the meaning of the terminal state differs.
- Each type has its own set of reachable states (FR7) — it is not one
  state machine with a type parameter.

## State sets

| type | reachable states |
|---|---|
| sale, pre-authorization | `Idle`, `AwaitingCard`, `CardDetected`, `AwaitingPin` (only when `pinRequired`), `OnlineAuth`, `Approved`, `Declined`, `Cancelled`, `TechnicalError` |
| capture, refund, reversal | `Idle`, `OnlineAuth`, `Approved`, `Declined`, `Cancelled`, `TechnicalError` |

Follow-up types enter `ActiveTransaction` directly in `OnlineAuth`;
`AwaitingCard`, `CardDetected` and `AwaitingPin` are not reachable for them.
`cancel` and `technicalFailure` still apply because they start inside
`ActiveTransaction`.

## Authorization request for follow-up types

- `AuthorizationRequest.cardData` is `null`, `pin` is `null`, and
  `reference` is the identifier passed to the entry point.
- `AuthorizationRequest.amount` is the amount passed to `capture` or
  `refund`; for `reverse(id)` it is `null` because the application does
  not supply an amount and the core is stateless — the acquirer resolves
  the held amount from `reference`.
- The core does not store the original transaction and does not verify
  that `reference` exists. The acquirer/issuer authorizes or declines the
  reference; an unknown reference ends in `Declined` with `CardRejected`
  (no new error code).
