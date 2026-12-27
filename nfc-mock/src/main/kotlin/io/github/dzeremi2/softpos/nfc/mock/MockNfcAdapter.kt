package io.github.dzeremi2.softpos.nfc.mock

import io.github.dzeremi2.softpos.core.Outcome
import io.github.dzeremi2.softpos.core.port.CardData
import io.github.dzeremi2.softpos.core.port.NfcPort

/**
 * Reference mock of [NfcPort] (FR5). It simulates card reading without a
 * physical device or vendor SDK.
 *
 * The scenario is configured through [result]; the default is a successful
 * read of a card that does not require a PIN. See `spec/06-api.md`.
 */
class MockNfcAdapter(
    private val result: Outcome<CardData> = Outcome.Success(
        CardData(token = DEFAULT_CARD_TOKEN, pinRequired = false),
    ),
) : NfcPort {
    override fun readCard(): Outcome<CardData> = result

    private companion object {
        const val DEFAULT_CARD_TOKEN = "mock-card-token"
    }
}
