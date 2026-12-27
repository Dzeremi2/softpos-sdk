# Quality, tests and repository

Source: NFR5–NFR10 and the acceptance criteria in Chapter 2.

## Tests (must cover)

- every defined transition of the state machine **and** unreachable ones
  (NFR4);
- the state readable without subscribing (FR6);
- a single place where state is announced (FR1); the listener fires only
  when the state value changes (`pinFailed` keeps `AwaitingPin` and emits
  no notification);
- every error type has a code, `severity` and `recovery`; the same kind of
  error has the same code in both port implementations (FR3, FR8);
- a transaction walk against the mock, including the no-PIN branch and the
  declined branch;
- follow-up types start in `OnlineAuth` and pass the previous transaction
  identifier as `reference`; the core retains no card data or transaction
  registry;
- programmer contract violations fail fast and are not `TransactionError`
  (`05-error-model.md`);
- the same application logic against two NFC interface implementations (NFR11);
- the core builds without Android; imports contain no `android` packages (NFR2).

## Tooling

| area | tool |
|---|---|
| build | Gradle (Kotlin DSL), multi-module; JVM target 17 |
| tests | JUnit 5 |
| static analysis | detekt |
| API documentation | Dokka (HTML) |
| CI | GitHub Actions: build + static analysis + tests |

## The repository must contain

- `LICENSE` — Apache 2.0 (NFR5);
- `README.md` — what the library is and **is not** (FR9), usage example;
- `CONTRIBUTING.md` — contribution rules (NFR6);
- `CODE_OF_CONDUCT.md` — community code of conduct (NFR6);
- `.github/workflows/` — CI (NFR7);
- tests and a sample application (NFR8).

## Documentation

- KDoc comments on the public API → Dokka (NFR9).
- The library introduction states explicitly what the core does not do
  (FR9): cryptography, key management, calling the acquirer.
