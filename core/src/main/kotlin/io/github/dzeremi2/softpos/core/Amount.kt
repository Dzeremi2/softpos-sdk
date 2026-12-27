package io.github.dzeremi2.softpos.core

/**
 * Positive monetary amount in the smallest currency units.
 *
 * For example, `Amount(25_000)` is 250.00 CZK or EUR. Currency exponent and
 * formatting are the application's responsibility. See `spec/09-open-questions.md`
 * (decision 2).
 */
@JvmInline
value class Amount(val minorUnits: Long) {
    init {
        require(minorUnits > 0) { "Amount must be positive" }
    }
}
