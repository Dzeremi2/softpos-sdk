package io.softpos.sdk.sample

import io.softpos.sdk.auth.mock.MockAuthorizationAdapter
import io.softpos.sdk.core.Amount
import io.softpos.sdk.core.Outcome
import io.softpos.sdk.nfc.mock.MockNfcAdapter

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
