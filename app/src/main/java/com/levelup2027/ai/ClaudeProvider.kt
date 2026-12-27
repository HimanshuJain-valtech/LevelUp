package com.levelup2027.ai

import com.anthropic.client.AnthropicClient
import com.anthropic.client.okhttp.AnthropicOkHttpClient
import com.anthropic.core.JsonValue
import com.anthropic.core.LogLevel
import com.anthropic.errors.AnthropicInvalidDataException
import com.anthropic.errors.AnthropicIoException
import com.anthropic.errors.AnthropicServiceException
import com.anthropic.models.messages.JsonOutputFormat
import com.anthropic.models.messages.MessageCreateParams
import com.anthropic.models.messages.OutputConfig
import com.levelup2027.domain.CoachSchema
import kotlin.jvm.optionals.getOrNull

/** The only file that uses the Anthropic SDK. */
class ClaudeProvider : CoachProvider {
    override fun complete(apiKey: String, model: String, system: String, user: String): CoachResponse =
        call(apiKey) { client ->
            val schema = JsonOutputFormat.Schema.builder()
                .putAllAdditionalProperties(CoachSchema.json.mapValues { JsonValue.from(it.value) })
                .build()
            val params = MessageCreateParams.builder()
                .model(model)
                .maxTokens(COACH_MAX_TOKENS)
                .system(system)
                .addUserMessage(user)
                .outputConfig(
                    OutputConfig.builder()
                        .effort(OutputConfig.Effort.MEDIUM)
                        .format(JsonOutputFormat.builder().schema(schema).build())
                        .build(),
                )
                .build()
            val message = client.messages().create(params)
            val usage = CoachUsage(message.usage().inputTokens(), message.usage().outputTokens())
            val error = CoachErrors.fromStopReason(message.stopReason().getOrNull()?.asString())
            if (error != null) throw CoachException(error, usage)
            // The last text block holds the JSON.
            val text = message.content().mapNotNull { it.text().getOrNull()?.text() }.lastOrNull()
                ?: throw CoachException(CoachError.BAD_REPLY, usage)
            CoachResponse(text, usage)
        }

    override fun test(apiKey: String, model: String) {
        call(apiKey) { client -> client.models().retrieve(model) }
    }

    private fun <T> call(apiKey: String, block: (AnthropicClient) -> T): T =
        try {
            // Never fromEnv: the key and the host are given here and nowhere else.
            val client = AnthropicOkHttpClient.builder()
                .apiKey(apiKey)
                .baseUrl("https://api.anthropic.com")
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
        } catch (e: AnthropicServiceException) {
            throw CoachException(CoachErrors.fromStatus(e.statusCode()))
        } catch (e: AnthropicIoException) {
            throw CoachException(CoachErrors.fromIo(e))
        } catch (e: AnthropicInvalidDataException) {
            throw CoachException(CoachError.BAD_REPLY)
        } catch (e: Exception) {
            throw CoachException(CoachError.UNKNOWN)
        } catch (e: LinkageError) {
            throw CoachException(CoachError.UNKNOWN)
        }
}
