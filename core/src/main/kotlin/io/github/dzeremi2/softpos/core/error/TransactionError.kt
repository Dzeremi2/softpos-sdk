package io.github.dzeremi2.softpos.core.error

/**
 * Closed hierarchy of transaction errors (FR3).
 *
 * Every error carries a unique [code], [severity] and [recovery]. Vendor
 * response codes are translated into this model in the port implementation.
 * See `spec/05-error-model.md`.
 */
sealed interface TransactionError {
    val code: ErrorCode
    val severity: Severity
    val recovery: Recovery
}

/**
 * Wrong PIN entered. The transaction continues in `AwaitingPin`.
 */
data object PinFailed : TransactionError {
    override val code: ErrorCode = ErrorCode.PinFailed
    override val severity: Severity = Severity.Warning
    override val recovery: Recovery = Recovery.Retry
}

/**
 * The issuer declined the transaction.
 */
data object CardRejected : TransactionError {
    override val code: ErrorCode = ErrorCode.CardRejected
    override val severity: Severity = Severity.Error
    override val recovery: Recovery = Recovery.NewTransaction
}

/**
 * Not enough funds on the card.
 */
data object InsufficientFunds : TransactionError {
    override val code: ErrorCode = ErrorCode.InsufficientFunds
    override val severity: Severity = Severity.Error
    override val recovery: Recovery = Recovery.NewTransaction
}

/**
 * The card is blocked.
 */
data object CardBlocked : TransactionError {
    override val code: ErrorCode = ErrorCode.CardBlocked
    override val severity: Severity = Severity.Error
    override val recovery: Recovery = Recovery.CallIssuer
}

/**
 * Time limit exceeded.
 */
data object Timeout : TransactionError {
    override val code: ErrorCode = ErrorCode.Timeout
    override val severity: Severity = Severity.Critical
    override val recovery: Recovery = Recovery.Retry
}

/**
 * Connection to the acquirer failed.
 */
data object CommunicationError : TransactionError {
    override val code: ErrorCode = ErrorCode.CommunicationError
    override val severity: Severity = Severity.Critical
    override val recovery: Recovery = Recovery.Retry
}
