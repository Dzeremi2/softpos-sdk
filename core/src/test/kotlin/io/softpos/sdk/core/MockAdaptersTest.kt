package io.softpos.sdk.core

import io.softpos.sdk.core.port.CardData
import io.softpos.sdk.core.port.NfcPort
import io.softpos.sdk.core.port.AuthorizationPort
import io.softpos.sdk.core.port.AuthorizationRequest
import io.softpos.sdk.core.port.AuthorizationDecision
import io.softpos.sdk.core.state.TransactionState
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Assertions.assertThrows
import org.junit.jupiter.api.Test

class MockAdaptersTest {
    private class StaticNfcPort(private val result: Outcome<CardData>) : NfcPort {
        override fun readCard(): Outcome<CardData> = result
    }

    private class StaticAuthorizationPort : AuthorizationPort {
        override fun authorize(request: AuthorizationRequest): Outcome<AuthorizationDecision> =
            Outcome.Success(AuthorizationDecision.Approved)
    }

    @Test
    fun `ports can be implemented outside the core`() {
        val core = SoftPosCore(
            nfc = StaticNfcPort(Outcome.Success(CardData("token", pinRequired = false))),
            authorization = StaticAuthorizationPort(),
        )
        val result = core.startSale(Amount(100))
        assertTrue(result is Outcome.Success<*>)
        assertEquals(TransactionState.Approved, core.state)
    }

    @Test
    fun `blank card token is rejected`() {
        assertThrows(IllegalArgumentException::class.java) {
            CardData(token = " ", pinRequired = false)
        }
    }
}
