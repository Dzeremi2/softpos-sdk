package io.github.dzeremi2.softpos.nfc.mock

import io.github.dzeremi2.softpos.core.Outcome
import io.github.dzeremi2.softpos.core.error.Timeout
import io.github.dzeremi2.softpos.core.port.CardData
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class MockNfcAdapterTest {
    @Test
    fun `default returns a card without PIN`() {
        val result = MockNfcAdapter().readCard()
        assertTrue(result is Outcome.Success<*>)
        assertFalse((result as Outcome.Success<CardData>).value.pinRequired)
    }

    @Test
    fun `configured card data is returned`() {
        val card = CardData(token = "configured-token", pinRequired = true)
        val result = MockNfcAdapter(Outcome.Success(card)).readCard()
        assertEquals(Outcome.Success(card), result)
    }

    @Test
    fun `configured failure is returned`() {
        val result = MockNfcAdapter(Outcome.Failure(Timeout)).readCard()
        assertEquals(Outcome.Failure(Timeout), result)
    }
}
