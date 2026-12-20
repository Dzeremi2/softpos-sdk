# Contributing

## Before you start

- Read [`spec/`](spec/) — especially `spec/02-requirements.md` and
  `spec/03-architecture.md`.
- A change that contradicts the specification needs a specification
  change (and a rationale) first.

## Workflow

1. Branch from `main`: `git checkout -b feat/<what>` or `fix/<what>`.
2. Small commits with a descriptive message: what changed and why.
3. `./gradlew build detekt` must pass.
4. Pull request against `main`. `main` is protected; direct pushes are
   not possible.
5. The PR must have a green CI.

## Code

- Kotlin, official style (`kotlin.code.style=official`).
- English identifiers, comments and documentation.
- Public API has KDoc.
- Errors are not thrown, they are returned (NFR3) — in the return type.
- `core` must have no Android dependency (NFR2).

## Tests

- A new feature means a new test.
- Tests run without a physical device and without a vendor SDK (NFR1).

## Behaviour

See [`CODE_OF_CONDUCT.md`](CODE_OF_CONDUCT.md).
