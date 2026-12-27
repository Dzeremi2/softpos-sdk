package io.softpos.sdk.auth.mock

import io.softpos.sdk.core.Outcome
import io.softpos.sdk.core.error.CardRejected
import io.softpos.sdk.core.error.CommunicationError
import io.softpos.sdk.core.port.AuthorizationDecision
import io.softpos.sdk.core.port.AuthorizationRequest
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

class MockAuthorizationAdapterTest {
    private val request = AuthorizationRequest(
        amount = null,
        cardData = null,
        pin = null,
        reference = null,
    )

    @Test
    fun `default approves the request`() {
        val result = MockAuthorizationAdapter().authorize(request)
        assertEquals(Outcome.Success(AuthorizationDecision.Approved), result)
    }

    @Test
    fun `configured decision is returned`() {
        val decision = Outcome.Success(AuthorizationDecision.Declined(CardRejected))
        val result = MockAuthorizationAdapter(decision).authorize(request)
        assertEquals(decision, result)
    }

    @Test
    fun `configured failure is returned`() {
        val result = MockAuthorizationAdapter(
            Outcome.Failure(CommunicationError),
        ).authorize(request)
        assertEquals(Outcome.Failure(CommunicationError), result)
    }
}
