package io.github.dzeremi2.softpos.auth.mock

import io.github.dzeremi2.softpos.core.Outcome
import io.github.dzeremi2.softpos.core.error.CardRejected
import io.github.dzeremi2.softpos.core.error.CommunicationError
import io.github.dzeremi2.softpos.core.port.AuthorizationDecision
import io.github.dzeremi2.softpos.core.port.AuthorizationRequest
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
