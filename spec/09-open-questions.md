# Open questions and decisions

What the design in Chapter 3 does not settle and what has been decided
before implementation. Resolved items stay here as a record; the binding
details live in the referenced spec files.

## Decided

1. **Error return type** (NFR3) — a custom sealed result, not
   `kotlin.Result`:

   ```kotlin
   sealed interface Outcome<out T> {
       data class Success<T>(val value: T) : Outcome<T>
       data class Failure(val error: TransactionError) : Outcome<Nothing>
   }
   ```

   Entry points and ports use `Outcome`. Transaction errors are values;
   programmer contract violations are not `TransactionError` and fail fast
   (`IllegalStateException` for a wrong-state call, `IllegalArgumentException`
   for an invalid argument). See `05-error-model.md` and `06-api.md`.

2. **Amount type** — `@JvmInline value class Amount(val minorUnits: Long)`,
   whole number in the smallest currency units. No `Float`/`Double`, no
   fixed `×1000`. Currency exponent and formatting belong to the
   application; CZK/EUR use exponent 2.

3. **Transaction identifier type** — `@JvmInline value class TransactionId(val value: String)`.
   The core generates a UUID in `start*` and returns it as
   `Outcome<TransactionId>`; all five entry points return the new
   transaction identifier. Follow-up types take the previous identifier
   as `reference`. The core is stateless between transactions — it does
   not keep a registry of finished transactions or retained card data.

4. **groupId and package names** — `io.github.dzeremi2.softpos.*` (see
   `03-architecture.md`); the personal nickname `cz.dzeremi` is no longer
   used.

5. **JDK and Kotlin versions** — Kotlin 2.1.20; modules use
   `jvmToolchain(17)` so the bytecode target is 17. CI runs Gradle on
   Java 21 and foojay provisions the JDK 17 toolchain. Detekt 1.23.8 with
   Kotlin 2.1.20 has been verified by `./gradlew build detekt`.

6. **Mock naming** — already binding: `MockNfcAdapter`,
   `MockAuthorizationAdapter`.

7. **`CardDetected` and the PIN decision** — `pinRequired: Boolean` is a
   fact carried by `CardData`. The adapter supplies the fact; the core
   owns the guard and the transition (`AwaitingPin` vs. `OnlineAuth`). No
   EMV/CVM logic in the core.

8. **Threading and listener** — single-threaded, deterministic core.
   Entry points and ports run synchronously on the caller's thread. The
   listener is `var listener: StateListener?` (`fun interface`);
   `onStateChanged` is invoked synchronously after the state is replaced
   and before the entry point returns. It has no return value, so the
   core never waits for a reply — the thesis wording "asynchronous
   notification" means a message without a response, not another thread
   or executor. The listener is called only when the state value changes;
   `pinFailed` keeps `AwaitingPin` and emits no notification. The current
   state is exposed as the `state` property (FR6).

9. **Outcome semantics** — `Success(value)` means the command was
   executed and the machine advanced as far as it could; `Failure(error)`
   means a transaction error occurred during the call and the same error
   is carried by the resulting state. A wrong-state call fails with
   `IllegalStateException` and is not part of `TransactionError`.

10. **Follow-up transaction states** — capture, refund and reversal enter
    `ActiveTransaction` directly in `OnlineAuth`; they never visit
    `AwaitingCard`, `CardDetected` or `AwaitingPin` (`cancel` and
    `technicalFailure` still apply). Their reachable state sets are in
    `07-transaction-types.md`.

11. **Authorization port signature** — `AuthorizationPort.authorize` takes an
    `AuthorizationRequest(amount, cardData, pin, reference)` and returns
    `Outcome<AuthorizationDecision>`. `cardData`, `pin` and `reference`
    are nullable as described in `03-architecture.md`; for `reverse(id)`
    `amount` is `null` because the application supplies no amount and the
    stateless core lets the acquirer resolve it from `reference`. An
    unknown reference is declined by the acquirer/issuer through the
    normal decision path (`Declined`, `CardRejected`), not by the core.

12. **PIN failure detection** — the authorization adapter decides whether a
    PIN is correct by returning `AuthorizationDecision.Declined(PinFailed)`.
    The core maps that result in `submitPin` to the `pinFailed`
    self-transition: `AwaitingPin` stays unchanged, no notification is
    emitted and `submitPin` returns `Outcome.Failure(PinFailed)`.

13. **Mock configuration** — both mocks take an `Outcome` result with a
    default that allows an ordinary approved sale without parameters
    (NFR10); see `06-api.md`.

## Required updates to the thesis text

- **Authorization port signature** (Section 3.5 and the sequence diagram
  label): `authorize(amount, cardData, pin)` changes to
  `authorize(request: AuthorizationRequest)`; `AuthorizationRequest`
  carries `reference` for follow-up transactions. The code and the thesis
  must match.
- **Notifications** (Section 3.5): clarify that "asynchronous
  notification" means a message with no response; implementation calls
  the listener synchronously on the caller's thread as described above.
- **NFR3** (Chapter 2): clarify that transaction errors are returned as
  values, while programmer contract violations fail fast and are not
  transaction errors.
- **Follow-up states** (Section 3.3): the thesis does not draw the state
  set of capture, refund and reversal; align the text with
  `07-transaction-types.md`.
- **`nfc-android`** (Section 3.1): the module is not implemented; the text
  has to be reconciled — not the code extended.

## Open points

- **Number of PIN attempts** — not part of the model; it is the
  application's business.
