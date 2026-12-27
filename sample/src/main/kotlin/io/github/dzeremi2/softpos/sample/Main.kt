package io.github.dzeremi2.softpos.sample

import io.github.dzeremi2.softpos.auth.mock.MockAuthorizationAdapter
import io.github.dzeremi2.softpos.core.Amount
import io.github.dzeremi2.softpos.core.Outcome
import io.github.dzeremi2.softpos.nfc.mock.MockNfcAdapter

/**
 * Runs the sample application against the reference mocks.
 */
private const val SAMPLE_AMOUNT_MINOR_UNITS = 25_000L

fun main() {
    val application = SampleApplication(
        nfc = MockNfcAdapter(),
        authorization = MockAuthorizationAdapter(),
    )
    when (val result = application.pay(Amount(SAMPLE_AMOUNT_MINOR_UNITS))) {
        is Outcome.Success -> println("Approved: ${result.value.value}")
        is Outcome.Failure -> println("Failed: ${result.error.code}")
    }
}
