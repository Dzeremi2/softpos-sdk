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
- The common part of the flow is shared (`AwaitingCard` → `CardDetected` →
  `OnlineAuth`); the meaning of the terminal state differs.
- Each type has its own set of states (FR7) — it is not one state machine
  with a type parameter.

`TODO` — the exact set of states for the follow-up types (without card
reading) is not drawn in Chapter 3; fill in before implementing.
