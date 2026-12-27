package io.softpos.sdk.core

import io.softpos.sdk.core.error.ErrorCode
import io.softpos.sdk.core.error.Recovery
import io.softpos.sdk.core.error.Severity
import io.softpos.sdk.core.error.TransactionError
import io.softpos.sdk.core.error.CardBlocked
import io.softpos.sdk.core.error.CardRejected
import io.softpos.sdk.core.error.CommunicationError
import io.softpos.sdk.core.error.InsufficientFunds
import io.softpos.sdk.core.error.PinFailed
import io.softpos.sdk.core.error.Timeout
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertThrows
import org.junit.jupiter.api.Test

class ErrorModelTest {
    private val errors: List<TransactionError> = listOf(
        PinFailed,
        CardRejected,
        InsufficientFunds,
        CardBlocked,
        Timeout,
        CommunicationError,
    )

    @Test
    fun `every error has the code severity and recovery from the model`() {
        val expected = mapOf(
            PinFailed to Triple(ErrorCode.PinFailed, Severity.Warning, Recovery.Retry),
            CardRejected to Triple(ErrorCode.CardRejected, Severity.Error, Recovery.NewTransaction),
            InsufficientFunds to Triple(
                ErrorCode.InsufficientFunds,
                Severity.Error,
                Recovery.NewTransaction,
            ),
            CardBlocked to Triple(ErrorCode.CardBlocked, Severity.Error, Recovery.CallIssuer),
            Timeout to Triple(ErrorCode.Timeout, Severity.Critical, Recovery.Retry),
            CommunicationError to Triple(
                ErrorCode.CommunicationError,
                Severity.Critical,
                Recovery.Retry,
            ),
        )
        assertEquals(errors.size, errors.map { it.code }.distinct().size)
        for (error in errors) {
            val (code, severity, recovery) = expected.getValue(error)
            assertEquals(code, error.code)
            assertEquals(severity, error.severity)
            assertEquals(recovery, error.recovery)
        }
    }

    @Test
    fun `invalid values fail fast`() {
        assertThrows(IllegalArgumentException::class.java) { Amount(0) }
        assertThrows(IllegalArgumentException::class.java) { Amount(-1) }
        assertThrows(IllegalArgumentException::class.java) { TransactionId(" ") }
    }
}
