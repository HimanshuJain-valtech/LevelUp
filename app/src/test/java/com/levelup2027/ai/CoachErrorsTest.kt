package com.levelup2027.ai

import java.io.IOException
import java.io.InterruptedIOException
import java.net.SocketTimeoutException
import java.net.UnknownHostException
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class CoachErrorsTest {
    @Test
    fun mapsStatusCodes() {
        assertEquals(CoachError.BAD_KEY, CoachErrors.fromStatus(401))
        assertEquals(CoachError.BILLING, CoachErrors.fromStatus(402))
        assertEquals(CoachError.MODEL_NOT_FOUND, CoachErrors.fromStatus(404))
        assertEquals(CoachError.RATE_LIMIT, CoachErrors.fromStatus(429))
        assertEquals(CoachError.BAD_REQUEST, CoachErrors.fromStatus(400))
        assertEquals(CoachError.SERVER, CoachErrors.fromStatus(529))
        assertEquals(CoachError.UNKNOWN, CoachErrors.fromStatus(418))
    }

    @Test
    fun tellsTimeoutFromNoNetwork() {
        assertEquals(CoachError.TIMEOUT, CoachErrors.fromIo(IOException(SocketTimeoutException())))
        assertEquals(CoachError.TIMEOUT, CoachErrors.fromIo(InterruptedIOException("timeout")))
        assertEquals(CoachError.NO_NETWORK, CoachErrors.fromIo(IOException(UnknownHostException())))
    }

    @Test
    fun onlyAFinishedTurnIsUsable() {
        assertNull(CoachErrors.fromStopReason("end_turn"))
        assertEquals(CoachError.REFUSAL, CoachErrors.fromStopReason("refusal"))
        assertEquals(CoachError.TRUNCATED, CoachErrors.fromStopReason("max_tokens"))
        assertEquals(CoachError.SCHEMA_FAILED, CoachErrors.fromStopReason("schema_enforcement_failed"))
        assertEquals(CoachError.BAD_REPLY, CoachErrors.fromStopReason(null))
    }
}
