package io.softpos.sdk.sample

import io.softpos.sdk.auth.mock.MockAuthorizationAdapter
import io.softpos.sdk.core.Amount
import io.softpos.sdk.core.Outcome
import io.softpos.sdk.core.error.CardRejected
import io.softpos.sdk.core.port.AuthorizationDecision
import io.softpos.sdk.core.port.CardData
import io.softpos.sdk.core.port.NfcPort
import io.softpos.sdk.core.state.TransactionState
import io.softpos.sdk.nfc.mock.MockNfcAdapter
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class SampleApplicationTest {
    private class SecondNfcAdapter(
        private val card: CardData,
    ) : NfcPort {
        override fun readCard(): Outcome<CardData> = Outcome.Success(card)
    }

    private val amount = Amount(25_000)
    private val pinCard = CardData(token = "sample-token", pinRequired = true)

    @Test
    fun `default configuration approves a sale without extra parameters`() {
        val application = SampleApplication(
            nfc = MockNfcAdapter(),
            authorization = MockAuthorizationAdapter(),
        )
        val result = application.pay(amount)
        assertTrue(result is Outcome.Success<*>)
        assertEquals(TransactionState.Approved, application.core.state)
        assertEquals(
            listOf(
                TransactionState.AwaitingCard,
                TransactionState.CardDetected(
                    CardData(token = "mock-card-token", pinRequired = false),
                ),
                TransactionState.OnlineAuth,
                TransactionState.Approved,
            ),
            application.states,
        )
    }

    @Test
    fun `same application logic works with two NFC implementations`() {
        val adapters: List<Pair<NfcPort, CardData>> = listOf(
            MockNfcAdapter(Outcome.Success(pinCard)) to pinCard,
            SecondNfcAdapter(pinCard) to pinCard,
        )
        for ((nfc, card) in adapters) {
            val application = SampleApplication(
                nfc = nfc,
                authorization = MockAuthorizationAdapter(),
            )
            val result = application.pay(amount)
            assertTrue(result is Outcome.Success<*>)
            assertEquals(TransactionState.Approved, application.core.state)
            assertEquals(
                listOf(
                    TransactionState.AwaitingCard,
                    TransactionState.CardDetected(card),
                    TransactionState.AwaitingPin,
                    TransactionState.OnlineAuth,
                    TransactionState.Approved,
                ),
                application.states,
            )
        }
    }

    @Test
    fun `declined authorization is reported to the application`() {
        val application = SampleApplication(
            nfc = MockNfcAdapter(),
            authorization = MockAuthorizationAdapter(
                Outcome.Success(AuthorizationDecision.Declined(CardRejected)),
            ),
        )
        val result = application.pay(amount)
        assertEquals(Outcome.Failure(CardRejected), result)
        assertEquals(TransactionState.Declined(CardRejected), application.core.state)
    }
}
