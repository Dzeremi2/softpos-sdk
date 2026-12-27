package io.github.dzeremi2.softpos.core

import io.github.dzeremi2.softpos.core.error.TransactionError

/**
 * Result of an operation that can fail with a [TransactionError].
 *
 * Errors are domain values, never exceptions (NFR3). See `spec/05-error-model.md`
 * and `spec/06-api.md`.
 */
sealed interface Outcome<out T> {
    /**
     * The operation succeeded and produced [value].
     */
    data class Success<T>(val value: T) : Outcome<T>

    /**
     * The operation failed with a transaction error from the core error model.
     */
    data class Failure(val error: TransactionError) : Outcome<Nothing>
}
