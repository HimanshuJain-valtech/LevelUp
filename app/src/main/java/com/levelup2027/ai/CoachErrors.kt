package com.levelup2027.ai

import java.io.InterruptedIOException

object CoachErrors {
    fun fromStatus(status: Int): CoachError = when (status) {
        400, 413, 422 -> CoachError.BAD_REQUEST
        401 -> CoachError.BAD_KEY
        402 -> CoachError.BILLING
        403 -> CoachError.FORBIDDEN
        404 -> CoachError.MODEL_NOT_FOUND
        408, 504 -> CoachError.TIMEOUT
        429 -> CoachError.RATE_LIMIT
        in 500..599 -> CoachError.SERVER
        else -> CoachError.UNKNOWN
    }

    /** A connection failure: a timeout if any cause says so, else no network. */
    fun fromIo(failure: Throwable): CoachError {
        val causes = generateSequence(failure) { it.cause }.take(10)
        return if (causes.any { it is InterruptedIOException }) CoachError.TIMEOUT else CoachError.NO_NETWORK
    }

    /** Null only for a complete reply. */
    fun fromStopReason(reason: String?): CoachError? = when (reason) {
        "end_turn" -> null
        "refusal" -> CoachError.REFUSAL
        "max_tokens", "model_context_window_exceeded" -> CoachError.TRUNCATED
        "schema_enforcement_failed" -> CoachError.SCHEMA_FAILED
        else -> CoachError.BAD_REPLY
    }
}
