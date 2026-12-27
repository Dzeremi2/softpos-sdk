package io.github.dzeremi2.softpos.core.state

import io.github.dzeremi2.softpos.core.error.TransactionError
import io.github.dzeremi2.softpos.core.port.CardData

/**
 * Closed hierarchy of transaction states (FR2).
 *
 * States are immutable values (NFR4). [ActiveTransaction] is the composite
 * state containing the payment flow; the terminal states sit outside it. See
 * `spec/04-state-machine.md`.
 */
sealed interface TransactionState {
    /**
     * Composite state covering the payment flow. `cancel` and
     * `technicalFailure` leave it from every inner state.
     */
    sealed interface ActiveTransaction : TransactionState

    /**
     * No transaction is in progress.
     */
    data object Idle : TransactionState

    /**
     * Transaction started; waiting for `NfcPort` to read a card.
     */
    data object AwaitingCard : ActiveTransaction

    /**
     * Card read; holder-verification data is available.
     */
    data class CardDetected(val cardData: CardData) : ActiveTransaction

    /**
     * PIN entry is in progress.
     */
    data object AwaitingPin : ActiveTransaction

    /**
     * Waiting for the authorization decision via `AuthorizationPort`.
     */
    data object OnlineAuth : ActiveTransaction

    /**
     * Transaction approved.
     */
    data object Approved : TransactionState

    /**
     * Transaction declined; carries the reason from the error model.
     */
    data class Declined(val error: TransactionError) : TransactionState

    /**
     * Technical failure; carries the error from the error model.
     */
    data class TechnicalError(val error: TransactionError) : TransactionState

    /**
     * Transaction cancelled by the application or the card issuer.
     */
    data object Cancelled : TransactionState
}
