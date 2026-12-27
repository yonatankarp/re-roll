package com.yonatankarp.reroll.importer.model

import com.yonatankarp.reroll.importer.value.Value
import java.time.Duration
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

// A llama-server asked through its chat completions, never one off this machine unless allowed.
class LlamaClientTest {
    private val aRequest = ModelRequest(
        "You write a scroll's power.", "Scroll: Mist\nA veil.", Value.Mapping(listOf("type" to Value.Text("object"))), 64, 0.2, 42,
    )

    private fun askedOf(reply: String, status: Int = 200): String = FakeLlamaServer(reply, status).use { server ->
        assertFailsWith<ModelFailure> { LlamaClient(server.url).complete(aRequest) }.message.orEmpty()
    }

    @Test
    fun `only a server named by this machine's own address or name is on this machine`() {
        // Given
        val expected = listOf(
            "http://127.0.0.1:8181" to true, "http://localhost:8181" to true, "http://[::1]:8181" to true,
            "http://LOCALHOST:8181" to true, "http://127.0.0.1.evil.com" to false, "http://localhost@evil.com" to false,
            "http://localhost.evil.com:8181" to false, "http://0.0.0.0:8181" to false, "http://192.168.1.2:8181" to false,
            "https://api.example.com" to false, "127.0.0.1:8181" to false, "" to false,
        )

        // When
        val actual = expected.map { (url, _) -> url to isLoopbackUrl(url) }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a server off this machine is refused unless allowed`() {
        // Given
        val expected = "http://192.168.1.2:8181 isn't on this machine; pass --allow-remote to send book text there" to true

        // When
        val refused = assertFailsWith<IllegalArgumentException> { LlamaClient("http://192.168.1.2:8181") }.message
        val allowed = runCatching { LlamaClient("http://192.168.1.2:8181", allowRemote = true) }.isSuccess
        val actual = refused to allowed

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a request is sent as a chat completion held to its schema and the first choice is its answer`() {
        // Given
        val reply = """{"choices":[{"finish_reason":"stop","message":{"content":"{\"power\":1}"}},""" +
            """{"finish_reason":"length","message":{"content":"x"}}],"usage":{"completion_tokens":3}}"""
        val body = """{"messages":[{"role":"system","content":"You write a scroll's power."},{"role":"user","content":"Scroll: Mist\nA veil."}],""" +
            """"max_tokens":64,"temperature":0.2,"seed":42,"response_format":{"type":"json_schema","json_schema":{"name":"output","strict":true,"schema":{"type":"object"}}}}"""
        val expected = Triple(ModelResponse("{\"power\":1}", "stop"), "/v1/chat/completions", body)

        // When
        val actual = FakeLlamaServer(reply).use { server ->
            Triple(LlamaClient(server.url).complete(aRequest), server.path, server.body)
        }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a request is sent over HTTP 1 1 asking no upgrade and a reply under any status of success is read`() {
        // Given
        val reply = """{"choices":[{"finish_reason":"stop","message":{"content":"{}"}}],"usage":{"completion_tokens":1}}"""
        val expected = ModelResponse("{}", "stop") to null

        // When
        val actual = FakeLlamaServer(reply, status = 201).use { server -> LlamaClient(server.url).complete(aRequest) to server.upgrade }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a choice with no content or reason is an empty answer stopped for a reason unknown`() {
        // Given
        val reply = """{"choices":[{"finish_reason":null,"message":{"content":null}}],"usage":{"completion_tokens":0}}"""
        val expected = ModelResponse("", "unknown")

        // When
        val actual = FakeLlamaServer(reply).use { LlamaClient(it.url).complete(aRequest) }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a reply that is not JSON or no chat completion is told`() {
        // Given
        val replies = listOf(
            "<html>",
            """{"choices":[],"usage":{"completion_tokens":1}}""",
            """{"text":"hi"}""",
            """{"choices":[{"finish_reason":"stop","message":{"content":"{}"}}]}""",
            """{"choices":[{"finish_reason":"stop","message":{"content":"{}"}},{"finish_reason":1,"message":{"content":"x"}}],"usage":{"completion_tokens":1}}""",
        )
        val expected = listOf("llama-server's reply isn't JSON") + List(4) { "llama-server's reply isn't a chat completion" }

        // When
        val actual = replies.map { askedOf(it) }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a server that refuses is told with its status and words`() {
        // Given
        val expected = "llama-server returned 503: model not loaded"

        // When
        val actual = askedOf("model not loaded", 503)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a server that stops answering is given up on`() {
        // Given
        val expected = "llama-server didn't answer within 1 s"

        // When
        val actual = FakeLlamaServer("{}", delayMillis = 2000).use { server ->
            assertFailsWith<ModelFailure> { LlamaClient(server.url, timeout = Duration.ofMillis(600)).complete(aRequest) }.message
        }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a server that cannot be reached is told`() {
        // Given
        val closed = FakeLlamaServer("{}").apply { close() }
        val expected = "llama-server at ${closed.url}"

        // When
        val actual = assertFailsWith<ModelFailure> { LlamaClient(closed.url).complete(aRequest) }.message?.substringBefore(" can't be reached: ")

        // Then
        assertEquals(expected, actual)
    }
}
