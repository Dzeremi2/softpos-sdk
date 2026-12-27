package io.github.dzeremi2.softpos.core.error

/**
 * Recommendation for the application after a [TransactionError]. It is advice,
 * not a state-machine transition. See `spec/05-error-model.md`.
 */
enum class Recovery {
    Retry,
    NewTransaction,
    CallIssuer,
}
