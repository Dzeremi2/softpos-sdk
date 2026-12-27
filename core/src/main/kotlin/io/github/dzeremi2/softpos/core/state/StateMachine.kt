package io.github.dzeremi2.softpos.core.state

/**
 * Applies [event] to this state and returns the next immutable state.
 *
 * Throws [IllegalStateException] when no edge exists for the current state and
 * event; the caller reports that as a programmer error. See
 * `spec/04-state-machine.md`.
 */
internal fun TransactionState.transition(event: TransactionEvent): TransactionState =
    when (this) {
        is TransactionState.Idle,
        is TransactionState.Approved,
        is TransactionState.Declined,
        is TransactionState.Cancelled,
        is TransactionState.TechnicalError,
        -> transitionFromInactive(event)
        is TransactionState.ActiveTransaction -> transitionActive(this, event)
    }

private fun TransactionState.transitionFromInactive(event: TransactionEvent): TransactionState =
    when (event) {
        is TransactionEvent.Start -> event.initialState
        is TransactionEvent.CardRead,
        is TransactionEvent.PinRequired,
        is TransactionEvent.PinNotRequired,
        is TransactionEvent.PinFailed,
        is TransactionEvent.PinSubmitted,
        is TransactionEvent.Approved,
        is TransactionEvent.Declined,
        is TransactionEvent.Cancel,
        is TransactionEvent.TechnicalFailure,
        -> invalidTransition(event)
    }

private fun transitionActive(
    state: TransactionState.ActiveTransaction,
    event: TransactionEvent,
): TransactionState =
    when (state) {
        is TransactionState.AwaitingCard -> transitionAwaitingCard(event)
        is TransactionState.CardDetected -> transitionCardDetected(event)
        is TransactionState.AwaitingPin -> transitionAwaitingPin(event)
        is TransactionState.OnlineAuth -> transitionOnlineAuth(event)
    }

private fun transitionAwaitingCard(event: TransactionEvent): TransactionState =
    when (event) {
        is TransactionEvent.CardRead -> TransactionState.CardDetected(event.cardData)
        is TransactionEvent.Cancel -> TransactionState.Cancelled
        is TransactionEvent.TechnicalFailure -> TransactionState.TechnicalError(event.error)
        is TransactionEvent.Start,
        is TransactionEvent.PinRequired,
        is TransactionEvent.PinNotRequired,
        is TransactionEvent.PinFailed,
        is TransactionEvent.PinSubmitted,
        is TransactionEvent.Approved,
        is TransactionEvent.Declined,
        -> invalidTransition("AwaitingCard", event)
    }

private fun transitionCardDetected(event: TransactionEvent): TransactionState =
    when (event) {
        is TransactionEvent.PinRequired -> TransactionState.AwaitingPin
        is TransactionEvent.PinNotRequired -> TransactionState.OnlineAuth
        is TransactionEvent.Cancel -> TransactionState.Cancelled
        is TransactionEvent.TechnicalFailure -> TransactionState.TechnicalError(event.error)
        is TransactionEvent.Start,
        is TransactionEvent.CardRead,
        is TransactionEvent.PinFailed,
        is TransactionEvent.PinSubmitted,
        is TransactionEvent.Approved,
        is TransactionEvent.Declined,
        -> invalidTransition("CardDetected", event)
    }

private fun transitionAwaitingPin(event: TransactionEvent): TransactionState =
    when (event) {
        is TransactionEvent.PinFailed -> TransactionState.AwaitingPin
        is TransactionEvent.PinSubmitted -> TransactionState.OnlineAuth
        is TransactionEvent.Cancel -> TransactionState.Cancelled
        is TransactionEvent.TechnicalFailure -> TransactionState.TechnicalError(event.error)
        is TransactionEvent.Start,
        is TransactionEvent.CardRead,
        is TransactionEvent.PinRequired,
        is TransactionEvent.PinNotRequired,
        is TransactionEvent.Approved,
        is TransactionEvent.Declined,
        -> invalidTransition("AwaitingPin", event)
    }

private fun transitionOnlineAuth(event: TransactionEvent): TransactionState =
    when (event) {
        is TransactionEvent.Approved -> TransactionState.Approved
        is TransactionEvent.Declined -> TransactionState.Declined(event.error)
        is TransactionEvent.Cancel -> TransactionState.Cancelled
        is TransactionEvent.TechnicalFailure -> TransactionState.TechnicalError(event.error)
        is TransactionEvent.Start,
        is TransactionEvent.CardRead,
        is TransactionEvent.PinRequired,
        is TransactionEvent.PinNotRequired,
        is TransactionEvent.PinFailed,
        is TransactionEvent.PinSubmitted,
        -> invalidTransition("OnlineAuth", event)
    }

private fun invalidTransition(
    stateName: String,
    event: TransactionEvent,
): Nothing = error("Event $event is not valid in state $stateName")

private fun invalidTransition(event: TransactionEvent): Nothing =
    error("Event $event is not valid in an inactive state")
