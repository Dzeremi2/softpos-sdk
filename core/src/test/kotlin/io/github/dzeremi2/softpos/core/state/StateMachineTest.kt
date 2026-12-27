package io.github.dzeremi2.softpos.core.state

import io.github.dzeremi2.softpos.core.error.CardRejected
import io.github.dzeremi2.softpos.core.error.Timeout
import io.github.dzeremi2.softpos.core.port.CardData
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertThrows
import org.junit.jupiter.api.Test

class StateMachineTest {
    private val card = CardData(token = "token", pinRequired = true)
    private val declinedError = CardRejected
    private val technicalError = Timeout

    private val activeStates = listOf(
        TransactionState.AwaitingCard,
        TransactionState.CardDetected(card),
        TransactionState.AwaitingPin,
        TransactionState.OnlineAuth,
    )

    private val inactiveStates = listOf(
        TransactionState.Idle,
        TransactionState.Approved,
        TransactionState.Declined(declinedError),
        TransactionState.Cancelled,
        TransactionState.TechnicalError(technicalError),
    )

    private val allStates = activeStates + inactiveStates

    private val allEvents = listOf(
        TransactionEvent.Start(TransactionState.AwaitingCard),
        TransactionEvent.CardRead(card),
        TransactionEvent.PinRequired,
        TransactionEvent.PinNotRequired,
        TransactionEvent.PinFailed,
        TransactionEvent.PinSubmitted,
        TransactionEvent.Approved,
        TransactionEvent.Declined(declinedError),
        TransactionEvent.Cancel,
        TransactionEvent.TechnicalFailure(technicalError),
    )

    @Test
    fun `defined transitions reach the expected state`() {
        assertEquals(
            TransactionState.CardDetected(card),
            TransactionState.AwaitingCard.transition(TransactionEvent.CardRead(card)),
        )
        assertEquals(
            TransactionState.AwaitingPin,
            TransactionState.CardDetected(card).transition(TransactionEvent.PinRequired),
        )
        assertEquals(
            TransactionState.OnlineAuth,
            TransactionState.CardDetected(card).transition(TransactionEvent.PinNotRequired),
        )
        assertEquals(
            TransactionState.AwaitingPin,
            TransactionState.AwaitingPin.transition(TransactionEvent.PinFailed),
        )
        assertEquals(
            TransactionState.OnlineAuth,
            TransactionState.AwaitingPin.transition(TransactionEvent.PinSubmitted),
        )
        assertEquals(
            TransactionState.Approved,
            TransactionState.OnlineAuth.transition(TransactionEvent.Approved),
        )
        assertEquals(
            TransactionState.Declined(declinedError),
            TransactionState.OnlineAuth.transition(TransactionEvent.Declined(declinedError)),
        )
    }

    @Test
    fun `cancel and technical failure leave every active state`() {
        for (state in activeStates) {
            assertEquals(TransactionState.Cancelled, state.transition(TransactionEvent.Cancel))
            assertEquals(
                TransactionState.TechnicalError(technicalError),
                state.transition(TransactionEvent.TechnicalFailure(technicalError)),
            )
        }
    }

    @Test
    fun `start enters the initial state from idle and every terminal state`() {
        for (state in inactiveStates) {
            assertEquals(
                TransactionState.AwaitingCard,
                state.transition(TransactionEvent.Start(TransactionState.AwaitingCard)),
            )
            assertEquals(
                TransactionState.OnlineAuth,
                state.transition(TransactionEvent.Start(TransactionState.OnlineAuth)),
            )
        }
    }

    @Test
    fun `every defined pair transitions and every unreachable pair throws`() {
        for (state in allStates) {
            for (event in allEvents) {
                if (isDefined(state, event)) {
                    state.transition(event)
                } else {
                    assertThrows(IllegalStateException::class.java) {
                        state.transition(event)
                    }
                }
            }
        }
    }

    private fun isDefined(state: TransactionState, event: TransactionEvent): Boolean =
        when (state) {
            is TransactionState.ActiveTransaction -> when (event) {
                is TransactionEvent.Start -> false
                is TransactionEvent.Cancel,
                is TransactionEvent.TechnicalFailure,
                -> true
                is TransactionEvent.CardRead -> state is TransactionState.AwaitingCard
                is TransactionEvent.PinRequired,
                is TransactionEvent.PinNotRequired,
                -> state is TransactionState.CardDetected
                is TransactionEvent.PinFailed,
                is TransactionEvent.PinSubmitted,
                -> state is TransactionState.AwaitingPin
                is TransactionEvent.Approved,
                is TransactionEvent.Declined,
                -> state is TransactionState.OnlineAuth
            }
            is TransactionState.Idle,
            is TransactionState.Approved,
            is TransactionState.Declined,
            is TransactionState.Cancelled,
            is TransactionState.TechnicalError,
            -> event is TransactionEvent.Start
        }
}
