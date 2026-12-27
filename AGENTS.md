# AGENTS.md

Guidance for coding agents (and humans in a hurry) working in this repository.

## What this project is

`softpos-sdk` is an open-source core for handling payment transactions on
SoftPOS devices (Kotlin). It is a **library**, not a terminal application:
the application calls the core and the core decides the transaction flow.

**Source of truth: [`spec/`](spec/).** If this file and `spec/` disagree,
`spec/` wins. The specification is distilled from a bachelor's thesis;
the thesis text is the final authority above both.

Read these before writing code:

| file | what it settles |
|---|---|
| `spec/02-requirements.md` | FR1–FR10, NFR1–NFR11, acceptance criteria |
| `spec/03-architecture.md` | modules, ports, dependency injection |
| `spec/04-state-machine.md` | states, events, transitions, guards |
| `spec/05-error-model.md` | error hierarchy, `severity`, `recovery` |
| `spec/06-api.md` | entry points, listener, state reading |
| `spec/07-transaction-types.md` | the five transaction types |
| `spec/09-open-questions.md` | what is still undecided (ask, do not guess) |

## Non-negotiable rules

1. **`core` is pure Kotlin** — no Android, no vendor SDK, only the Kotlin
   standard library (NFR2). No `android.*` import may ever appear in `core`.
2. **Errors are values, never exceptions** (NFR3). Every public entry point
   returns transaction errors in `Outcome`; only programmer contract
   violations (wrong state, invalid argument) fail fast with
   `IllegalStateException` / `IllegalArgumentException` (see
   `spec/05-error-model.md`).
3. **States are immutable** (NFR4). A transition creates a new instance;
   the core holds a reference to the current state and replaces it.
4. **Closed sets** (FR2): state type and event type are `sealed`; every
   `when` over them is exhaustive and has **no `else` branch**.
5. **Error codes come only from the error model** (FR3). Never invent a
   `code`, never let a vendor/scheme response code leak into `core` —
   translation happens in the adapter.
6. **No cryptography, no key handling, no acquirer calls** anywhere in the
   repository (FR9, `spec/01-scope.md`).
7. **The core never chooses an implementation.** Ports arrive through the
   constructor (DI); `core` must not construct an adapter, not even a mock.
8. **Public API has KDoc** and the library states what it does *not* do
   (NFR9, FR9).

## Modules and dependency direction

```
sample  ─▶  core  ─▶  NfcPort, AuthorizationPort
              ▲
nfc-mock  ────┘   (implements NfcPort)
auth-mock ────┘   (implements AuthorizationPort)
```

- `core` sees no adapter, no sample, nothing but Kotlin stdlib.
- `sample`, `nfc-mock`, `auth-mock` may depend on `core`; `core` on none of them.
- A new adapter module is welcome; changing `core` to accommodate one is not (NFR11).

## Build and checks

```bash
./gradlew build          # compile + tests
./gradlew detekt         # static analysis
./gradlew dokkaGenerate  # API documentation (HTML)
```

All three must pass before a commit leaves your machine. CI runs exactly
these on every push and PR; `main` is protected and requires a green CI.

The JDK 17 toolchain (`jvmToolchain(17)`) is resolved automatically
(foojay resolver) — do not pin a local JDK path. CI runs Gradle on JDK 21.

## Conventions

- **English everywhere** — code, comments, KDoc, docs, commit messages.
- Names are binding (they appear in the thesis and in the diagrams):
  `NfcPort`, `AuthorizationPort`, `MockNfcAdapter`,
  `MockAuthorizationAdapter`, `TransactionError`, `onStateChanged`,
  state names exactly as in `spec/04-state-machine.md`.
- Kotlin official style (`kotlin.code.style=official`); no reformatting of
  code you did not otherwise touch.
- Keep the code and `spec/` in sync. If you **decide** something listed in
  `spec/09-open-questions.md`, change the spec in the same PR and say so
  in the PR description.
- Do not duplicate the specification into KDoc. Link to the spec file and
  state the contract; the spec remains the single text to edit.

## Tests

- Every new behaviour gets a test; tests must map to the acceptance
  criteria in `spec/02-requirements.md`.
- Tests run without a physical device and without a vendor SDK (NFR1) —
  use `nfc-mock` and `auth-mock`.
- Cover every defined transition **and** the unreachable ones (NFR4).
- Test names read as sentences (`module compiles`, `pinFailed keeps state`).

## Git

- Branch from `main`: `feat/<what>`, `fix/<what>`, `docs/<what>`.
- Small commits, English message: what changed and why.
- Pull request against `main`; `main` is protected — no direct pushes.
- Do not rewrite history of a branch someone else is reviewing.

## Definition of done

- [ ] `./gradlew build detekt dokkaGenerate` passes locally
- [ ] new behaviour is covered by tests; acceptance criteria untouched or added
- [ ] no new dependency in `core` (if unavoidable, justify in the PR)
- [ ] `spec/` updated when a decision was made, or the open question is named in the PR
- [ ] English only
- [ ] PR description says what changed and why (one paragraph is enough)

## Common mistakes to avoid

- adding `android.*` to `core` "just for a quick check" — it breaks NFR2 and CI
- throwing an exception for a business error instead of returning it
- inventing an error code, or exposing a vendor code in a public type
- putting mock adapters inside `core` so "tests are simpler"
- keeping card data or a transaction registry inside `core` — `core` is stateless between transactions
- spawning threads/executors in `core` — the core is single-threaded and deterministic
- adding a dependency (serialization, logging) to `core` without deciding it in the spec
- implementing more than the PR is about — the scope is fixed by `spec/01-scope.md`
