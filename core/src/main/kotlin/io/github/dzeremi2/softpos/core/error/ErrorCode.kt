package io.github.dzeremi2.softpos.core.error

/**
 * Stable error code of a [TransactionError]. Every error has a unique code.
 * See `spec/05-error-model.md`.
 */
enum class ErrorCode {
    PinFailed,
    CardRejected,
    InsufficientFunds,
    CardBlocked,
    Timeout,
    CommunicationError,
}
