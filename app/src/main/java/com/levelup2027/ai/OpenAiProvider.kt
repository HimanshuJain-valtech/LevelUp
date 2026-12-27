package com.levelup2027.ai

import com.levelup2027.domain.CoachSchema
import com.openai.client.OpenAIClient
import com.openai.client.okhttp.OpenAIOkHttpClient
import com.openai.core.JsonValue
import com.openai.core.LogLevel
import com.openai.errors.OpenAIInvalidDataException
import com.openai.errors.OpenAIIoException
import com.openai.errors.OpenAIServiceException
import com.openai.models.responses.ResponseCreateParams
import com.openai.models.responses.ResponseFormatTextJsonSchemaConfig
import com.openai.models.responses.ResponseTextConfig
import kotlin.jvm.optionals.getOrNull

/** The only file that uses the OpenAI SDK. */
class OpenAiProvider : CoachProvider {
    override fun complete(apiKey: String, model: String, system: String, user: String): CoachResponse =
        call(apiKey) { client ->
            val schema = ResponseFormatTextJsonSchemaConfig.Schema.builder()
                .putAllAdditionalProperties(CoachSchema.json.mapValues { JsonValue.from(it.value) })
                .build()
            val format = ResponseFormatTextJsonSchemaConfig.builder()
                .name("routine")
                .schema(schema)
                .strict(true)
                .build()
            val params = ResponseCreateParams.builder()
                .model(model)
                .instructions(system)
                .input(user)
                .maxOutputTokens(COACH_MAX_TOKENS)
                // The reply is not kept on the provider's side for later retrieval.
                .store(false)
                .text(ResponseTextConfig.builder().format(format).build())
                .build()
            val response = client.responses().create(params)
            val tokens = response.usage().getOrNull()
            val usage = CoachUsage(
                tokens?.inputTokens()?.getOrNull() ?: 0L,
                tokens?.outputTokens()?.getOrNull() ?: 0L,
            )
            val contents = response.output().getOrNull().orEmpty()
                .mapNotNull { it.message().getOrNull() }
                .flatMap { it.content().getOrNull().orEmpty() }
            if (contents.any { it.refusal().isPresent }) throw CoachException(CoachError.REFUSAL, usage)
            when (response.status().getOrNull()?.asString()) {
                "completed" -> Unit
                "incomplete" -> {
                    val reason = response.incompleteDetails().getOrNull()?.reason()?.getOrNull()?.asString()
                    val error = if (reason == "content_filter") CoachError.REFUSAL else CoachError.TRUNCATED
                    throw CoachException(error, usage)
                }
                "failed" -> throw CoachException(CoachError.SERVER, usage)
                else -> throw CoachException(CoachError.BAD_REPLY, usage)
            }
            val text = contents.mapNotNull { it.outputText().getOrNull()?.text()?.getOrNull() }.lastOrNull()
                ?: throw CoachException(CoachError.BAD_REPLY, usage)
            CoachResponse(text, usage)
        }

    override fun test(apiKey: String, model: String) {
        call(apiKey) { client ->
            if (model.isBlank()) client.models().list() else client.models().retrieve(model)
        }
    }

    override fun models(apiKey: String): List<String> = call(apiKey) { client ->
        client.models().list().data().getOrNull().orEmpty().mapNotNull { it.id().getOrNull() }.sorted()
    }

    private fun <T> call(apiKey: String, block: (OpenAIClient) -> T): T =
        try {
            // Never fromEnv: the key and the host are given here and nowhere else.
            val client = OpenAIOkHttpClient.builder()
                .apiKey(apiKey)
                .baseUrl("https://api.openai.com/v1")
                .timeout(COACH_TIMEOUT)
                .maxRetries(1)
                .logLevel(LogLevel.OFF)
                .build()
            try {
                block(client)
            } finally {
                client.close()
            }
        } catch (e: CoachException) {
            throw e
        } catch (e: OpenAIServiceException) {
            throw CoachException(CoachErrors.fromStatus(e.statusCode()))
        } catch (e: OpenAIIoException) {
            throw CoachException(CoachErrors.fromIo(e))
        } catch (e: OpenAIInvalidDataException) {
            throw CoachException(CoachError.BAD_REPLY)
        } catch (e: Exception) {
            throw CoachException(CoachError.UNKNOWN)
        } catch (e: LinkageError) {
            throw CoachException(CoachError.UNKNOWN)
        }
}
