package com.yonatankarp.reroll.importer.model

import com.yonatankarp.reroll.importer.json.jsonLine
import com.yonatankarp.reroll.importer.json.jsonValue
import com.yonatankarp.reroll.importer.value.Value
import java.io.IOException
import java.net.URI
import java.net.URISyntaxException
import java.net.http.HttpClient
import java.net.http.HttpRequest
import java.net.http.HttpResponse
import java.net.http.HttpTimeoutException
import java.time.Duration

/** Whether [url] names this machine: `127.0.0.1`, `localhost` or `[::1]`. */
fun isLoopbackUrl(url: String): Boolean {
    val host = try {
        URI(url).host
    } catch (_: URISyntaxException) {
        null
    }
    return host?.lowercase() in setOf("127.0.0.1", "localhost", "[::1]")
}

/**
 * A llama-server at [baseUrl] asked through its chat completions, each answer held to the request's schema. Prompts
 * carry book text, so a server not on this machine is refused unless [allowRemote]; one that does not answer within
 * [timeout] fails.
 */
class LlamaClient(
    private val baseUrl: String,
    allowRemote: Boolean = false,
    private val timeout: Duration = DEFAULT_TIMEOUT,
) : ModelClient {
    init {
        require(allowRemote || isLoopbackUrl(baseUrl)) { "$baseUrl isn't on this machine; pass --allow-remote to send book text there" }
    }

    // HTTP/1.1 as the oracle's fetch sent it, with no h2c upgrade asked of a server that speaks only that.
    private val http = HttpClient.newBuilder().version(HttpClient.Version.HTTP_1_1).build()

    override fun complete(request: ModelRequest): ModelResponse {
        val post = HttpRequest.newBuilder(URI.create("$baseUrl/v1/chat/completions"))
            .timeout(timeout)
            .header("Content-Type", "application/json")
            .POST(HttpRequest.BodyPublishers.ofString(jsonLine(bodyOf(request))))
            .build()
        val response = try {
            http.send(post, HttpResponse.BodyHandlers.ofString())
        } catch (_: HttpTimeoutException) {
            throw ModelFailure("llama-server didn't answer within ${Math.round(timeout.toMillis() / 1000.0)} s")
        } catch (problem: IOException) {
            throw ModelFailure("llama-server at $baseUrl can't be reached: ${problem.message ?: problem}")
        }
        if (response.statusCode() !in 200..299) throw ModelFailure("llama-server returned ${response.statusCode()}: ${response.body()}")
        val body = jsonValue(response.body()) ?: throw ModelFailure("llama-server's reply isn't JSON")
        return completionOf(body)
    }

    private fun bodyOf(request: ModelRequest) = Value.Mapping(
        listOf(
            "messages" to Value.Sequence(
                listOf("system" to request.system, "user" to request.prompt).map { (role, content) ->
                    Value.Mapping(listOf("role" to Value.Text(role), "content" to Value.Text(content)))
                },
            ),
            "max_tokens" to Value.Number(request.maxTokens.toDouble()),
            "temperature" to Value.Number(request.temperature),
            "seed" to Value.Number(request.seed.toDouble()),
            "response_format" to Value.Mapping(
                listOf(
                    "type" to Value.Text("json_schema"),
                    "json_schema" to Value.Mapping(
                        listOf("name" to Value.Text("output"), "strict" to Value.Flag(true), "schema" to request.schema),
                    ),
                ),
            ),
        ),
    )

    // The first choice's answer and why it stopped. A chat completion has at least one choice, each with a reason and
    // a message whose content is text or null, and a count of the tokens it took.
    private fun completionOf(body: Value): ModelResponse {
        val reply = body as? Value.Mapping ?: notACompletion()
        val choices = (reply["choices"] as? Value.Sequence)?.items?.takeIf { it.isNotEmpty() } ?: notACompletion()
        if ((reply["usage"] as? Value.Mapping)?.get("completion_tokens") !is Value.Number) notACompletion()
        val read = choices.map { choice ->
            val message = (choice as? Value.Mapping)?.get("message") as? Value.Mapping ?: notACompletion()
            textOrNull(choice["finish_reason"]) to textOrNull(message["content"])
        }
        val (reason, content) = read.first()
        return ModelResponse(content.orEmpty(), reason ?: "unknown")
    }

    // [value] as text, null where it is null; anything else, a value missing among them, is no chat completion.
    private fun textOrNull(value: Value?): String? = when (value) {
        is Value.Text -> value.text
        Value.Null -> null
        else -> notACompletion()
    }

    private fun notACompletion(): Nothing = throw ModelFailure("llama-server's reply isn't a chat completion")

    companion object {
        /** Generating over a book page on a laptop can take minutes, so only a server that has stopped answering is timed out. */
        val DEFAULT_TIMEOUT: Duration = Duration.ofMinutes(15)
    }
}
