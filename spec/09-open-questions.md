# Open questions

What the design in Chapter 3 does not settle and must be decided before
implementation.

## Decide first

1. **Error return type** (NFR3) — `Result<T, TransactionError>` or a
   custom `sealed` result. All signatures depend on it.
2. **Amount type** — `Long` in minor units or `BigDecimal`; how it is
   formatted and converted.
3. **Transaction identifier type** — `String` (UUID) or a value class;
   who generates it (core? application?).
4. **groupId and package names** — proposal `cz.dzeremi.softpos.*`.
5. **JDK and Kotlin versions** — what CI and the Android SDK allow.
6. **Mock naming** — already binding: `MockNfcAdapter`,
   `MockAuthorizationAdapter`.
7. **`CardDetected` and the PIN decision** — who owns the `pinRequired`
   rule (application? core? the card?) — in the text it is a guard on the
   transition, i.e. the core.

## Differences between the thesis and the implementation

- The thesis mentions `nfc-android` as the only platform-dependent module.
  If it is not implemented, the text (3.1) has to be reconciled — not the
  code extended.
- The thesis presents `onStateChanged(state)` as an asynchronous
  notification. The choice (synchronous call vs. dispatch on another
  thread) belongs to the implementation and must stay consistent with the text.

## Open points in Chapter 3

- The own set of states for the follow-up types (capture, refund,
  reversal) is not drawn (see `07-transaction-types.md`).
- The number of PIN attempts is not part of the model — it is the
  application's business.
