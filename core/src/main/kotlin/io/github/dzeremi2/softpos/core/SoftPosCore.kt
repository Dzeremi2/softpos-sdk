package io.github.dzeremi2.softpos.core

import io.github.dzeremi2.softpos.core.error.PinFailed
import io.github.dzeremi2.softpos.core.port.AuthorizationDecision
import io.github.dzeremi2.softpos.core.port.AuthorizationPort
import io.github.dzeremi2.softpos.core.port.AuthorizationRequest
import io.github.dzeremi2.softpos.core.port.CardData
import io.github.dzeremi2.softpos.core.port.NfcPort
import io.github.dzeremi2.softpos.core.state.TransactionEvent
import io.github.dzeremi2.softpos.core.state.TransactionState
import io.github.dzeremi2.softpos.core.state.transition
import java.util.UUID

/**
 * Payment transaction core.
 *
 * The core drives the transaction state machine and talks to NFC and
 * authorization only through [NfcPort] and [AuthorizationPort]. It is
 * single-threaded and deterministic, stateless between transactions, and never
 * performs cryptography, key management or acquirer calls (see
 * `spec/01-scope.md`, `spec/03-architecture.md`, `spec/06-api.md`).
 */
@Suppress("TooManyFunctions")
class SoftPosCore(
    private val nfc: NfcPort,
    private val authorization: AuthorizationPort,
) {
    /**
     * Single state listener (FR1); `null` when the application does not
     * subscribe. Notified only when the state value changes, after the state
     * is replaced and before the entry point returns. See `spec/06-api.md`.
     */
    var listener: StateListener? = null

    /**
     * Current transaction state, readable at any time without subscribing
     * (FR6). A terminal state stays readable until the next transaction starts.
     */
    var state: TransactionState = TransactionState.Idle
        private set

    private var active: ActiveTransactionContext? = null

    /**
     * Starts a sale: reads the card and walks the state machine as far as it
     * can. Returns the new transaction identifier on success, or the
     * transaction error that ended the transaction. See `spec/06-api.md` and
     * `spec/07-transaction-types.md`.
     */
    fun startSale(amount: Amount): Outcome<TransactionId> =
        startCardTransaction(amount = amount)

    /**
     * Starts a pre-authorization: same flow as a sale, the approved amount is
     * only held on the card. See `spec/07-transaction-types.md`.
     */
    fun startPreAuth(amount: Amount): Outcome<TransactionId> =
        startCardTransaction(amount = amount)

    /**
     * Captures [amount] of a previous pre-authorization identified by [id].
     * Starts directly in `OnlineAuth` and carries [id] as the reference. See
     * `spec/07-transaction-types.md`.
     */
    fun capture(id: TransactionId, amount: Amount): Outcome<TransactionId> =
        startFollowUpTransaction(amount = amount, reference = id)

    /**
     * Refunds [amount] of a previous sale identified by [id]. Starts directly
     * in `OnlineAuth` and carries [id] as the reference. See
     * `spec/07-transaction-types.md`.
     */
    fun refund(id: TransactionId, amount: Amount): Outcome<TransactionId> =
        startFollowUpTransaction(amount = amount, reference = id)

    /**
     * Reverses the transaction identified by [id]. Starts directly in
     * `OnlineAuth`; the amount is resolved by the acquirer from [id]. See
     * `spec/07-transaction-types.md`.
     */
    fun reverse(id: TransactionId): Outcome<TransactionId> =
        startFollowUpTransaction(amount = null, reference = id)

    /**
     * Submits the PIN in state `AwaitingPin`.
     *
     * A wrong PIN returns `Outcome.Failure(PinFailed)` and leaves the state
     * unchanged without notifying the listener. Calling this method outside
     * `AwaitingPin` is a programmer error ([IllegalStateException]). See
     * `spec/06-api.md`.
     */
    fun submitPin(pin: String): Outcome<Unit> {
        check(state is TransactionState.AwaitingPin) {
            "submitPin is allowed only in AwaitingPin, current state: $state"
        }
        require(pin.isNotBlank()) { "PIN must not be blank" }
        val context = checkNotNull(active) { "No active transaction" }
        val cardData = checkNotNull(context.cardData) { "Card data is missing" }
        val request = AuthorizationRequest(
            amount = context.amount,
            cardData = cardData,
            pin = pin,
            reference = context.reference,
        )
        return completeAuthorization(Unit, request, pinAttempt = true)
    }

    /**
     * Cancels the active transaction and moves it to `Cancelled`.
     *
     * Calling this method outside `ActiveTransaction` is a programmer error
     * ([IllegalStateException]). See `spec/06-api.md`.
     */
    fun cancel(): Outcome<Unit> {
        check(state is TransactionState.ActiveTransaction) {
            "cancel is allowed only inside an active transaction, current state: $state"
        }
        moveTo(state.transition(TransactionEvent.Cancel))
        return Outcome.Success(Unit)
    }

    private fun startCardTransaction(amount: Amount): Outcome<TransactionId> {
        val context = ActiveTransactionContext(
            id = generateTransactionId(),
            amount = amount,
            reference = null,
            cardData = null,
        )
        val firstState = state.transition(TransactionEvent.Start(TransactionState.AwaitingCard))
        active = context
        moveTo(firstState)
        return when (val readResult = nfc.readCard()) {
            is Outcome.Failure -> {
                moveTo(TransactionState.TechnicalError(readResult.error))
                Outcome.Failure(readResult.error)
            }
            is Outcome.Success -> {
                val cardData = readResult.value
                active = context.copy(cardData = cardData)
                moveTo(state.transition(TransactionEvent.CardRead(cardData)))
                if (cardData.pinRequired) {
                    moveTo(state.transition(TransactionEvent.PinRequired))
                    Outcome.Success(context.id)
                } else {
                    moveTo(state.transition(TransactionEvent.PinNotRequired))
                    completeAuthorization(
                        success = context.id,
                        request = AuthorizationRequest(
                            amount = amount,
                            cardData = cardData,
                            pin = null,
                            reference = null,
                        ),
                        pinAttempt = false,
                    )
                }
            }
        }
    }

    private fun startFollowUpTransaction(
        amount: Amount?,
        reference: TransactionId,
    ): Outcome<TransactionId> {
        val context = ActiveTransactionContext(
            id = generateTransactionId(),
            amount = amount,
            reference = reference,
            cardData = null,
        )
        val firstState = state.transition(TransactionEvent.Start(TransactionState.OnlineAuth))
        active = context
        moveTo(firstState)
        val request = AuthorizationRequest(
            amount = amount,
            cardData = null,
            pin = null,
            reference = reference,
        )
        return completeAuthorization(context.id, request, pinAttempt = false)
    }

    private fun <T> completeAuthorization(
        success: T,
        request: AuthorizationRequest,
        pinAttempt: Boolean,
    ): Outcome<T> {
        val result = authorization.authorize(request)
        val pinFailure = if (pinAttempt) result.pinFailureOrNull() else null
        if (pinAttempt && pinFailure == null) {
            moveTo(state.transition(TransactionEvent.PinSubmitted))
        }
        if (pinFailure != null) {
            return Outcome.Failure(pinFailure)
        }
        return when (result) {
            is Outcome.Failure -> {
                moveTo(state.transition(TransactionEvent.TechnicalFailure(result.error)))
                Outcome.Failure(result.error)
            }
            is Outcome.Success -> when (val decision = result.value) {
                is AuthorizationDecision.Approved -> {
                    moveTo(state.transition(TransactionEvent.Approved))
                    Outcome.Success(success)
                }
                is AuthorizationDecision.Declined -> {
                    moveTo(state.transition(TransactionEvent.Declined(decision.error)))
                    Outcome.Failure(decision.error)
                }
            }
        }
    }

    private fun moveTo(newState: TransactionState) {
        if (newState == state) {
            return
        }
        state = newState
        if (newState !is TransactionState.ActiveTransaction) {
            active = null
        }
        listener?.onStateChanged(newState)
    }

    private data class ActiveTransactionContext(
        val id: TransactionId,
        val amount: Amount?,
        val reference: TransactionId?,
        val cardData: CardData?,
    )
}

private fun generateTransactionId(): TransactionId =
    TransactionId(UUID.randomUUID().toString())

private fun Outcome<AuthorizationDecision>.pinFailureOrNull(): PinFailed? =
    when (this) {
        is Outcome.Failure -> null
        is Outcome.Success -> when (val decision = value) {
            is AuthorizationDecision.Approved -> null
            is AuthorizationDecision.Declined -> decision.error as? PinFailed
        }
    }
