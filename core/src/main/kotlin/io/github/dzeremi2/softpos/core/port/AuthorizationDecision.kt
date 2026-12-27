package io.github.dzeremi2.softpos.core.port

import io.github.dzeremi2.softpos.core.error.TransactionError

/**
 * Decision returned by [AuthorizationPort].
 *
 * A refusal carries an error from the core error model (FR3); the adapter
 * translates any vendor or scheme response into it. See
 * `spec/05-error-model.md`.
 */
sealed interface AuthorizationDecision {
    /**
     * The transaction is approved.
     */
    data object Approved : AuthorizationDecision

    /**
     * The transaction is refused with a reason from the core error model.
     */
    data class Declined(val error: TransactionError) : AuthorizationDecision
}
