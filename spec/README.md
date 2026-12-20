# Implementation specification — SoftPOS SDK

Input for implementing the reference core. It was distilled from
Chapters 2 and 3 of the bachelor's thesis so that the code matches what
the thesis says (and what was defended).

**The thesis is the source of truth, not this directory.** If the
specification and a chapter disagree, the chapter is right and this
specification gets fixed.

## Files

| file | content | where in the thesis |
|---|---|---|
| `01-scope.md` | what is and is not in scope | 2.4 Scope limits |
| `02-requirements.md` | FR1–FR10, NFR1–NFR11, acceptance criteria | Chapter 2 |
| `03-architecture.md` | modules, ports, DI, dependencies | 3.1, 3.2 |
| `04-state-machine.md` | states, events, transitions | 3.3, Figure 3.2 |
| `05-error-model.md` | errors, `severity`, `recovery` | 3.4, Table 3.3 |
| `06-api.md` | public API, listener, state reading | 3.5, Figure 3.3 |
| `07-transaction-types.md` | five transaction types | 3.3, Table 3.2 |
| `08-quality.md` | tests, CI, documentation, licence | NFR5–NFR10 |
| `09-open-questions.md` | what is still undecided | — |

## Modules

| module | content | platform dependency |
|---|---|---|
| `core` | state machine, error model, ports | none (pure Kotlin) |
| `nfc-mock` | `MockNfcAdapter` — simulated card reading | none |
| `auth-mock` | `MockAuthorizationAdapter` — simulated decision | none |
| `nfc-android` | Android adapter of the NFC interface | Android SDK |
| `sample` | sample application (mock) | none |

`core` builds without the Android SDK (NFR2) and without any vendor SDK.

## Conventions

- Code identifiers in English (`NfcPort`, `TransactionState`,
  `PinFailed`); comments and documentation in English too.
- Type and member names are binding: the thesis introduces them as part
  of the design and they appear in the diagrams.
- `TODO` in this directory marks an undecided point, not a finished design.
