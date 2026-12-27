package io.github.dzeremi2.softpos.core.error

/**
 * Severity of a [TransactionError]. See `spec/05-error-model.md`.
 */
enum class Severity {
    Warning,
    Error,
    Critical,
}
