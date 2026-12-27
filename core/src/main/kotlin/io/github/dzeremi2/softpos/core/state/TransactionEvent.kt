package io.github.dzeremi2.softpos.core.state

import io.github.dzeremi2.softpos.core.error.TransactionError
import io.github.dzeremi2.softpos.core.port.CardData

/**
 * Closed set of state-machine events (FR2). See `spec/04-state-machine.md`.
 */
internal sealed interface TransactionEvent {
    data class Start(val initialState: TransactionState.ActiveTransaction) : TransactionEvent
    data class CardRead(val cardData: CardData) : TransactionEvent
    data object PinRequired : TransactionEvent
    data object PinNotRequired : TransactionEvent
    data object PinFailed : TransactionEvent
    data object PinSubmitted : TransactionEvent
    data object Approved : TransactionEvent
    data class Declined(val error: TransactionError) : TransactionEvent
    data object Cancel : TransactionEvent
    data class TechnicalFailure(val error: TransactionError) : TransactionEvent
}
