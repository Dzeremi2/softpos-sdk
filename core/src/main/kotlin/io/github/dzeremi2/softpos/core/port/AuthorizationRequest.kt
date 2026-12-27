package io.github.dzeremi2.softpos.core.port

import io.github.dzeremi2.softpos.core.Amount
import io.github.dzeremi2.softpos.core.TransactionId

/**
 * Input for [AuthorizationPort.authorize].
 *
 * For sale and pre-authorization [reference] is `null`; for follow-up types
 * [cardData] and [pin] are `null` and [reference] identifies the original
 * transaction. For a reversal [amount] is `null` because the acquirer resolves
 * the held amount from [reference]. See `spec/03-architecture.md` and
 * `spec/07-transaction-types.md`.
 */
data class AuthorizationRequest(
    val amount: Amount?,
    val cardData: CardData?,
    val pin: String?,
    val reference: TransactionId?,
)
