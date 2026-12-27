package com.levelup2027.ai

import java.time.Duration

enum class CoachProviderId { CLAUDE, OPENAI }

/** Everything that can go wrong, as the user is told about it. */
enum class CoachError {
    NO_KEY, BAD_KEY, FORBIDDEN, BILLING, NO_MODEL, MODEL_NOT_FOUND, BAD_REQUEST, RATE_LIMIT,
    NO_NETWORK, TIMEOUT, SERVER, REFUSAL, TRUNCATED, SCHEMA_FAILED, BAD_REPLY, BUSY, UNKNOWN,
}

data class CoachUsage(val inputTokens: Long, val outputTokens: Long)

data class CoachResponse(val text: String, val usage: CoachUsage)

/** Carries no message or cause from an SDK, so no request detail or key can travel with it. */
class CoachException(val error: CoachError, val usage: CoachUsage? = null) : Exception(error.name)

val COACH_TIMEOUT: Duration = Duration.ofSeconds(120)
const val COACH_MAX_TOKENS = 16_000L

/** Blocking calls. They throw only [CoachException]. */
interface CoachProvider {
    fun complete(apiKey: String, model: String, system: String, user: String): CoachResponse

    /** Checks the key and, if given, the model, without spending tokens. */
    fun test(apiKey: String, model: String)

    /** Models of the account; empty where the app does not offer a list. */
    fun models(apiKey: String): List<String> = emptyList()
}
