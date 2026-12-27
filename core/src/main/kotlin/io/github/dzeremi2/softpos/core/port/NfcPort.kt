package io.github.dzeremi2.softpos.core.port

import io.github.dzeremi2.softpos.core.Outcome

/**
 * Card data supplied by the NFC adapter.
 *
 * [pinRequired] is a fact decided by the adapter (card data / terminal
 * configuration); the core only applies the guard on the transition. See
 * `spec/03-architecture.md` and `spec/09-open-questions.md` (decision 7).
 */
data class CardData(
    val token: String,
    val pinRequired: Boolean,
) {
    init {
        require(token.isNotBlank()) { "Card token must not be blank" }
    }
}

/**
 * Port for reading a payment card (FR4). The core calls it in `AwaitingCard`
 * and never knows the platform implementation. See `spec/03-architecture.md`.
 */
interface NfcPort {
    /**
     * Reads the presented card or returns a transaction error (`Timeout`,
     * `CommunicationError`). See `spec/03-architecture.md`.
     */
    fun readCard(): Outcome<CardData>
}
