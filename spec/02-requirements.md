# Requirements

Verbatim from Chapter 2. The code is governed by this table; if the
implementation does not satisfy a requirement, that is a defect, not an
alternative.

## Functional requirements (FR)

| id | Requirement | What it means in code |
|---|---|---|
| FR1 | Single transaction control | the application registers **one** state listener and receives changes as data; no set of separate callbacks or hooks |
| FR2 | Transaction state as a closed hierarchy | the set of states is closed and fully exhaustible; a new state cannot be added without the listener knowing about it (sealed + exhaustive `when`) |
| FR3 | Single error model | errors are a **closed hierarchy** with `code`, `severity`, `recovery` attributes; the vendor error code is translated into this model in the port implementation |
| FR4 | Separate NFC interface | `core` talks to NFC only through an interface with no dependency on Android |
| FR5 | Mock implementation of NFC | an implementation of FR4 exists that simulates card reading and the state-machine walk without a physical device |
| FR6 | Open transaction state as the single source of truth | the current state can be read at any time and without subscribing to events |
| FR7 | Transaction types distinguished at API level | each type has its **own entry point** and its own set of states; not a string in a generic parameter |
| FR8 | Recoverable vs. non-recoverable errors | the model from FR3 distinguishes what can be retried from what ends the transaction |
| FR9 | Explicit statement of limits | the API documentation states that the core does not do cryptography or key management |
| FR10 | Separate authorization interface | the approval decision comes from the implementation of the authorization interface, chosen by the application; the reference implementation is a mock |

The five transaction types of FR7 are in `07-transaction-types.md`.

## Non-functional requirements (NFR)

| id | Requirement | What it means in code |
|---|---|---|
| NFR1 | Testability without hardware | all tests run without an NFC device and without a vendor SDK |
| NFR2 | Platform independence of the core | `core` has no dependency on Android or vendor libraries; the only allowed dependency is the Kotlin standard library |
| NFR3 | Exceptions as values | transaction errors are returned in the return type (`Outcome`), not thrown; programmer contract violations fail fast (see `05-error-model.md`) |
| NFR4 | Immutable states | state objects are immutable; a transition creates a new instance |
| NFR5 | Licence suitable for open source | Apache 2.0 |
| NFR6 | Contribution material | `CONTRIBUTING.md` and `CODE_OF_CONDUCT.md` in the repository |
| NFR7 | Automated checks | CI runs build, static analysis and tests on every change |
| NFR8 | Reference implementation available | public repository with the core, a demo application and tests |
| NFR9 | API documentation | HTML reference documentation generated from code comments |
| NFR10 | Convention over configuration | defaults allow an ordinary transaction without parameters |
| NFR11 | Portability of application logic | adding another platform must not require changes to application code |

## Acceptance criteria

A criterion is met only when it is verifiable by a test or by inspecting
the repository.

| requirements | criterion |
|---|---|
| FR1, FR2, FR6 | the application receives states through a single callback; the set of states is closed and exhaustible; the state is readable without subscribing |
| FR3, FR8 | every error has a unique code, severity and recovery; the same kind of error has the same code in both port implementations |
| FR4, NFR2 | the core compiles and runs without Android; core imports contain no `android` package |
| FR5, NFR1 | tests of the core and of the application above it run on a plain JVM; the repository contains a simulation of presenting a card |
| FR7 | all five types exist; each has its own entry point and its own set of states; the follow-up types require a transaction identifier |
| FR9, NFR9 | API documentation is generated from comments and the library introduction states its responsibility limits |
| FR10, NFR11 | an authorization interface with a mock exists, and a test runs the same application logic against the mock and against a second NFC interface implementation |
| NFR3 | in all public entry points of the core every transaction error is in the return type (`Outcome`); contract violations are not transaction errors |
| NFR4 | tests cover every defined transition including unreachable ones |
| NFR5–NFR8 | the repository contains a licence, contribution rules, a code of conduct, a CI definition and public source code |
| NFR10 | the default configuration runs an ordinary transaction without parameters |
