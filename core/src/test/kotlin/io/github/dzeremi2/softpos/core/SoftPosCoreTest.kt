package io.github.dzeremi2.softpos.core

import io.github.dzeremi2.softpos.core.error.CardBlocked
import io.github.dzeremi2.softpos.core.error.CardRejected
import io.github.dzeremi2.softpos.core.error.CommunicationError
import io.github.dzeremi2.softpos.core.error.InsufficientFunds
import io.github.dzeremi2.softpos.core.error.PinFailed
import io.github.dzeremi2.softpos.core.error.Timeout
import io.github.dzeremi2.softpos.core.error.TransactionError
import io.github.dzeremi2.softpos.core.port.AuthorizationDecision
import io.github.dzeremi2.softpos.core.port.AuthorizationPort
import io.github.dzeremi2.softpos.core.port.AuthorizationRequest
import io.github.dzeremi2.softpos.core.port.CardData
import io.github.dzeremi2.softpos.core.port.NfcPort
import io.github.dzeremi2.softpos.core.state.TransactionState
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNotEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertThrows
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class SoftPosCoreTest {
    private class FakeNfcPort(private val result: Outcome<CardData>) : NfcPort {
        var readCount: Int = 0
            private set

        override fun readCard(): Outcome<CardData> {
            readCount += 1
            return result
        }
    }

    private class RecordingAuthorizationPort(
        private val respond: (AuthorizationRequest) -> Outcome<AuthorizationDecision>,
    ) : AuthorizationPort {
        val requests: MutableList<AuthorizationRequest> = mutableListOf()

        override fun authorize(request: AuthorizationRequest): Outcome<AuthorizationDecision> {
            requests += request
            return respond(request)
        }
    }

    private val amount = Amount(25_000)
    private val noPinCard = CardData(token = "no-pin-token", pinRequired = false)
    private val pinCard = CardData(token = "pin-token", pinRequired = true)

    private fun approveAll(): RecordingAuthorizationPort =
        RecordingAuthorizationPort { Outcome.Success(AuthorizationDecision.Approved) }

    @Test
    fun `initial state is idle and readable without subscribing`() {
        val core = SoftPosCore(FakeNfcPort(Outcome.Success(noPinCard)), approveAll())
        assertEquals(TransactionState.Idle, core.state)
        assertNull(core.listener)
    }

    @Test
    fun `sale without PIN walks to approved and notifies every state change`() {
        val nfc = FakeNfcPort(Outcome.Success(noPinCard))
        val authorization = approveAll()
        val core = SoftPosCore(nfc, authorization)
        val observed = mutableListOf<TransactionState>()
        core.listener = StateListener { observed += it }

        val result = core.startSale(amount)

        assertTrue(result is Outcome.Success<*>)
        assertTrue((result as Outcome.Success<TransactionId>).value.value.isNotBlank())
        assertEquals(TransactionState.Approved, core.state)
        assertEquals(1, nfc.readCount)
        assertEquals(
            listOf(
                TransactionState.AwaitingCard,
                TransactionState.CardDetected(noPinCard),
                TransactionState.OnlineAuth,
                TransactionState.Approved,
            ),
            observed,
        )
        val request = authorization.requests.single()
        assertEquals(amount, request.amount)
        assertEquals(noPinCard, request.cardData)
        assertNull(request.pin)
        assertNull(request.reference)
    }

    @Test
    fun `sale with PIN stops in awaiting pin and approves after submitPin`() {
        val authorization = approveAll()
        val core = SoftPosCore(FakeNfcPort(Outcome.Success(pinCard)), authorization)
        val observed = mutableListOf<TransactionState>()
        core.listener = StateListener { observed += it }

        val started = core.startSale(amount)
        assertTrue(started is Outcome.Success<*>)
        assertEquals(TransactionState.AwaitingPin, core.state)
        assertEquals(
            listOf(
                TransactionState.AwaitingCard,
                TransactionState.CardDetected(pinCard),
                TransactionState.AwaitingPin,
            ),
            observed,
        )

        val pinResult = core.submitPin("1234")

        assertTrue(pinResult is Outcome.Success<*>)
        assertEquals(TransactionState.Approved, core.state)
        assertEquals(
            listOf(
                TransactionState.OnlineAuth,
                TransactionState.Approved,
            ),
            observed.drop(3),
        )
        assertEquals("1234", authorization.requests.single().pin)
    }

    @Test
    fun `wrong PIN keeps awaiting pin and emits no notification`() {
        val authorization = RecordingAuthorizationPort { request ->
            if (request.pin == "0000") {
                Outcome.Success(AuthorizationDecision.Declined(PinFailed))
            } else {
                Outcome.Success(AuthorizationDecision.Approved)
            }
        }
        val core = SoftPosCore(FakeNfcPort(Outcome.Success(pinCard)), authorization)
        val observed = mutableListOf<TransactionState>()
        core.listener = StateListener { observed += it }
        core.startSale(amount)
        val notificationCount = observed.size

        val wrong = core.submitPin("0000")

        assertEquals(Outcome.Failure(PinFailed), wrong)
        assertEquals(TransactionState.AwaitingPin, core.state)
        assertEquals(notificationCount, observed.size)

        val correct = core.submitPin("1234")
        assertTrue(correct is Outcome.Success<*>)
        assertEquals(TransactionState.Approved, core.state)
        assertEquals(notificationCount + 2, observed.size)
    }

    @Test
    fun `pre-authorization follows the same card flow`() {
        val core = SoftPosCore(FakeNfcPort(Outcome.Success(noPinCard)), approveAll())
        val result = core.startPreAuth(amount)
        assertTrue(result is Outcome.Success<*>)
        assertEquals(TransactionState.Approved, core.state)
    }

    @Test
    fun `unique transaction identifiers are generated`() {
        val core = SoftPosCore(FakeNfcPort(Outcome.Success(noPinCard)), approveAll())
        val first = core.startSale(amount) as Outcome.Success<TransactionId>
        val second = core.startSale(amount) as Outcome.Success<TransactionId>
        assertNotEquals(first.value, second.value)
        assertEquals(TransactionState.Approved, core.state)
    }

    @Test
    fun `submitPin outside awaiting pin is a programmer error`() {
        val core = SoftPosCore(FakeNfcPort(Outcome.Success(noPinCard)), approveAll())
        assertThrows(IllegalStateException::class.java) { core.submitPin("1234") }
        assertEquals(TransactionState.Idle, core.state)

        core.startSale(amount)
        assertThrows(IllegalStateException::class.java) { core.submitPin("1234") }
        assertEquals(TransactionState.Approved, core.state)
    }

    @Test
    fun `start while a transaction is active is a programmer error`() {
        val core = SoftPosCore(FakeNfcPort(Outcome.Success(pinCard)), approveAll())
        core.startSale(amount)
        assertThrows(IllegalStateException::class.java) { core.startSale(amount) }
        assertThrows(IllegalStateException::class.java) { core.startPreAuth(amount) }
        assertThrows(IllegalStateException::class.java) {
            core.capture(TransactionId("previous"), amount)
        }
        assertThrows(IllegalStateException::class.java) {
            core.refund(TransactionId("previous"), amount)
        }
        assertThrows(IllegalStateException::class.java) {
            core.reverse(TransactionId("previous"))
        }
        assertEquals(TransactionState.AwaitingPin, core.state)
    }

    @Test
    fun `new transaction can start after every terminal state`() {
        val approvedCore = SoftPosCore(FakeNfcPort(Outcome.Success(noPinCard)), approveAll())
        assertTrue(approvedCore.startSale(amount) is Outcome.Success<*>)
        assertEquals(TransactionState.Approved, approvedCore.state)
        assertTrue(approvedCore.startSale(amount) is Outcome.Success<*>)

        val declinedCore = SoftPosCore(
            FakeNfcPort(Outcome.Success(noPinCard)),
            RecordingAuthorizationPort {
                Outcome.Success(AuthorizationDecision.Declined(CardRejected))
            },
        )
        assertTrue(declinedCore.startSale(amount) is Outcome.Failure)
        assertEquals(TransactionState.Declined(CardRejected), declinedCore.state)
        assertTrue(declinedCore.startSale(amount) is Outcome.Failure)

        val errorCore = SoftPosCore(
            FakeNfcPort(Outcome.Failure(Timeout)),
            approveAll(),
        )
        assertTrue(errorCore.startSale(amount) is Outcome.Failure)
        assertEquals(TransactionState.TechnicalError(Timeout), errorCore.state)
        assertTrue(errorCore.startSale(amount) is Outcome.Failure)

        val cancelledCore = SoftPosCore(FakeNfcPort(Outcome.Success(pinCard)), approveAll())
        assertTrue(cancelledCore.startSale(amount) is Outcome.Success<*>)
        assertTrue(cancelledCore.cancel() is Outcome.Success<*>)
        assertEquals(TransactionState.Cancelled, cancelledCore.state)
        assertTrue(cancelledCore.startSale(amount) is Outcome.Success<*>)
    }

    @Test
    fun `cancel is allowed only inside an active transaction`() {
        val core = SoftPosCore(FakeNfcPort(Outcome.Success(pinCard)), approveAll())
        assertThrows(IllegalStateException::class.java) { core.cancel() }

        val observed = mutableListOf<TransactionState>()
        core.listener = StateListener { observed += it }
        core.startSale(amount)
        val result = core.cancel()

        assertEquals(Outcome.Success(Unit), result)
        assertEquals(TransactionState.Cancelled, core.state)
        assertEquals(TransactionState.Cancelled, observed.last())
        assertThrows(IllegalStateException::class.java) { core.cancel() }
    }

    @Test
    fun `card read failure moves to technical error`() {
        val core = SoftPosCore(FakeNfcPort(Outcome.Failure(Timeout)), approveAll())
        val observed = mutableListOf<TransactionState>()
        core.listener = StateListener { observed += it }

        val result = core.startSale(amount)

        assertEquals(Outcome.Failure(Timeout), result)
        assertEquals(TransactionState.TechnicalError(Timeout), core.state)
        assertEquals(
            listOf(
                TransactionState.AwaitingCard,
                TransactionState.TechnicalError(Timeout),
            ),
            observed,
        )
    }

    @Test
    fun `authorization technical failure moves to technical error`() {
        val core = SoftPosCore(
            FakeNfcPort(Outcome.Success(noPinCard)),
            RecordingAuthorizationPort { Outcome.Failure(CommunicationError) },
        )
        val observed = mutableListOf<TransactionState>()
        core.listener = StateListener { observed += it }

        val result = core.startSale(amount)

        assertEquals(Outcome.Failure(CommunicationError), result)
        assertEquals(TransactionState.TechnicalError(CommunicationError), core.state)
        assertEquals(TransactionState.TechnicalError(CommunicationError), observed.last())
    }

    @Test
    fun `declined decisions end in declined with the error`() {
        val errors: List<TransactionError> = listOf(
            CardRejected,
            InsufficientFunds,
            CardBlocked,
        )
        for (error in errors) {
            val core = SoftPosCore(
                FakeNfcPort(Outcome.Success(noPinCard)),
                RecordingAuthorizationPort {
                    Outcome.Success(AuthorizationDecision.Declined(error))
                },
            )
            val observed = mutableListOf<TransactionState>()
            core.listener = StateListener { observed += it }

            val result = core.startSale(amount)

            assertEquals(Outcome.Failure(error), result)
            assertEquals(TransactionState.Declined(error), core.state)
            assertEquals(
                listOf(
                    TransactionState.AwaitingCard,
                    TransactionState.CardDetected(noPinCard),
                    TransactionState.OnlineAuth,
                    TransactionState.Declined(error),
                ),
                observed,
            )
        }
    }

    @Test
    fun `capture and refund start in online auth with the reference`() {
        val reference = TransactionId("original-id")
        for (call in listOf<(SoftPosCore) -> Outcome<TransactionId>>(
            { it.capture(reference, Amount(10_000)) },
            { it.refund(reference, Amount(10_000)) },
        )) {
            val nfc = FakeNfcPort(Outcome.Success(noPinCard))
            val authorization = approveAll()
            val core = SoftPosCore(nfc, authorization)
            val observed = mutableListOf<TransactionState>()
            core.listener = StateListener { observed += it }

            val result = call(core)

            assertTrue(result is Outcome.Success<*>)
            assertEquals(TransactionState.Approved, core.state)
            assertEquals(0, nfc.readCount)
            assertEquals(
                listOf(TransactionState.OnlineAuth, TransactionState.Approved),
                observed,
            )
            assertEquals(
                AuthorizationRequest(
                    amount = Amount(10_000),
                    cardData = null,
                    pin = null,
                    reference = reference,
                ),
                authorization.requests.single(),
            )
        }
    }

    @Test
    fun `reverse sends no amount and the reference`() {
        val reference = TransactionId("original-id")
        val nfc = FakeNfcPort(Outcome.Success(noPinCard))
        val authorization = approveAll()
        val core = SoftPosCore(nfc, authorization)

        val result = core.reverse(reference)

        assertTrue(result is Outcome.Success<*>)
        assertEquals(TransactionState.Approved, core.state)
        assertEquals(0, nfc.readCount)
        assertEquals(
            AuthorizationRequest(
                amount = null,
                cardData = null,
                pin = null,
                reference = reference,
            ),
            authorization.requests.single(),
        )
    }

    @Test
    fun `follow-up decline ends in declined`() {
        val reference = TransactionId("original-id")
        val core = SoftPosCore(
            FakeNfcPort(Outcome.Success(noPinCard)),
            RecordingAuthorizationPort {
                Outcome.Success(AuthorizationDecision.Declined(CardRejected))
            },
        )
        val observed = mutableListOf<TransactionState>()
        core.listener = StateListener { observed += it }

        val result = core.capture(reference, Amount(10_000))

        assertEquals(Outcome.Failure(CardRejected), result)
        assertEquals(TransactionState.Declined(CardRejected), core.state)
        assertEquals(
            listOf(
                TransactionState.OnlineAuth,
                TransactionState.Declined(CardRejected),
            ),
            observed,
        )
    }
}
