package io.github.dzeremi2.softpos.sample

import io.github.dzeremi2.softpos.core.Amount
import io.github.dzeremi2.softpos.core.Outcome
import io.github.dzeremi2.softpos.core.SoftPosCore
import io.github.dzeremi2.softpos.core.StateListener
import io.github.dzeremi2.softpos.core.TransactionId
import io.github.dzeremi2.softpos.core.port.AuthorizationPort
import io.github.dzeremi2.softpos.core.port.NfcPort
import io.github.dzeremi2.softpos.core.state.TransactionState

/**
 * Sample application playing the "Application" role of the architecture.
 *
 * It wires the core with the ports supplied by the caller and runs a sale,
 * submitting the configured PIN when the card requires one. The same
 * application logic works with any [NfcPort] and [AuthorizationPort]
 * implementation (NFR11).
 */
class SampleApplication(
    nfc: NfcPort,
    authorization: AuthorizationPort,
    private val pin: String = DEFAULT_PIN,
) {
    /**
     * Core instance driven by this application.
     */
    val core: SoftPosCore = SoftPosCore(nfc = nfc, authorization = authorization)

    private val observedStates = mutableListOf<TransactionState>()

    /**
     * States received through the single listener, in order of notification.
     */
    val states: List<TransactionState>
        get() = observedStates.toList()

    init {
        core.listener = StateListener { state -> observedStates += state }
    }

    /**
     * Runs a sale for [amount] and submits [pin] if the card requires it.
     * Returns the transaction identifier when the transaction is approved, or
     * the transaction error that ended it.
     */
    fun pay(amount: Amount): Outcome<TransactionId> {
        val started = core.startSale(amount)
        return when {
            started is Outcome.Failure -> started
            core.state is TransactionState.AwaitingPin -> when (val pinResult = core.submitPin(pin)) {
                is Outcome.Failure -> pinResult
                is Outcome.Success -> started
            }
            else -> started
        }
    }

    private companion object {
        const val DEFAULT_PIN = "1234"
    }
}
