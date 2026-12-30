package com.levelup2027.ai

import java.util.concurrent.atomic.AtomicBoolean
import kotlin.concurrent.thread
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext

/** Holds the keys and runs one request at a time. Keys are never handed to the UI. */
class CoachService(private val vault: KeyVault) {
    private val claude by lazy { ClaudeProvider() }
    private val openAi by lazy { OpenAiProvider() }
    private val busy = AtomicBoolean(false)

    private fun provider(id: CoachProviderId): CoachProvider = when (id) {
        CoachProviderId.CLAUDE -> claude
        CoachProviderId.OPENAI -> openAi
    }

    suspend fun keyInfo(id: CoachProviderId): KeyInfo = withContext(Dispatchers.IO) { vault.info(id) }

    /** Spaces, line breaks and other characters a key cannot hold are dropped. */
    suspend fun saveKey(id: CoachProviderId, apiKey: String): Boolean {
        val clean = apiKey.filter { it.code in 33..126 }
        if (clean.isEmpty()) return false
        return withContext(Dispatchers.IO) { vault.save(id, clean) }
    }

    suspend fun deleteKey(id: CoachProviderId) = withContext(Dispatchers.IO) { vault.delete(id) }

    suspend fun deleteAllKeys(): Unit = withContext(Dispatchers.IO) {
        CoachProviderId.entries.forEach { vault.delete(it) }
    }

    suspend fun complete(id: CoachProviderId, model: String, system: String, user: String): CoachResponse {
        if (model.isBlank()) throw CoachException(CoachError.NO_MODEL)
        return run(id) { key -> provider(id).complete(key, model, system, user) }
    }

    suspend fun test(id: CoachProviderId, model: String) {
        run(id) { key -> provider(id).test(key, model) }
    }

    suspend fun models(id: CoachProviderId): List<String> = run(id) { key -> provider(id).models(key) }

    private suspend fun <T> run(id: CoachProviderId, call: (String) -> T): T {
        if (!busy.compareAndSet(false, true)) throw CoachException(CoachError.BUSY)
        try {
            return abandonable {
                val key = vault.read(id) ?: throw CoachException(CoachError.NO_KEY)
                call(key)
            }
        } finally {
            busy.set(false)
        }
    }

    /**
     * Runs a blocking SDK call on its own thread. Cancelling returns at once and interrupts
     * the thread, which stops retries and, on HTTP/2, the wait for the reply.
     */
    private suspend fun <T> abandonable(block: () -> T): T = suspendCancellableCoroutine { continuation ->
        val worker = thread(name = "coach-request", isDaemon = true) {
            continuation.resumeWith(runCatching(block))
        }
        continuation.invokeOnCancellation { worker.interrupt() }
    }
}
