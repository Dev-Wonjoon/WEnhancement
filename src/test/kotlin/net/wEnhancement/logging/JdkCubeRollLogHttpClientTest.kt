package net.wEnhancement.logging

import org.junit.jupiter.api.Test
import java.net.http.HttpRequest
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class JdkCubeRollLogHttpClientTest {
    @Test
    fun `postJson sends post request with json header`() {
        val sender = FakeHttpRequestSender()
        val config = CubeRollHttpLoggerConfig(
            enabled = true,
            backendUrl = "https://example.com/api/cube-events",
            apiKey = "secret-token",
            serverName = "server-1",
            queueSize = 10000,
            batchSize = 100,
            flushIntervalTicks = 200,
            requestTimeoutMillis = 3000,
            maxAttempts = 3,
            backoffMillis = 500
        )

        val client = JdkCubeRollLogHttpClient(config, sender)

        client.postJson("""{"eventType": "REROLL_APPLY"}""")

        val request = sender.requests.single()
        assertEquals("POST", request.method())
        assertEquals("https://example.com/api/cube-events", request.uri().toString())
        assertEquals("application/json", request.headers().firstValue("Content-Type").orElse(""))
        assertEquals("Bearer secret-token", request.headers().firstValue("Authorization").orElse(""))
        assertTrue(request.timeout().isPresent)
    }

    @Test
    fun `postJson omits authorization header when api key is blank`() {
        val sender = FakeHttpRequestSender()
        val config = CubeRollHttpLoggerConfig(
            enabled = true,
            backendUrl = "https://example.com/api/cube-events",
            apiKey = "",
            serverName = "server-1",
            queueSize = 10000,
            batchSize = 100,
            flushIntervalTicks = 200,
            requestTimeoutMillis = 3000,
            maxAttempts = 3,
            backoffMillis = 500
        )

        val client = JdkCubeRollLogHttpClient(config, sender)
        client.postJson("""{"eventType": "REROLL_APPLY"}""")

        val request = sender.requests.single()
        assertTrue(request.headers().firstValue("Authorization").isEmpty)
    }

    private class FakeHttpRequestSender : HttpRequestSender {
        val requests = mutableListOf<HttpRequest>()

        override fun send(request: HttpRequest): Int {
            requests += request
            return 204
        }
    }
}