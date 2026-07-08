package net.wEnhancement.logging

import java.net.URI
import java.net.http.HttpRequest
import java.time.Duration

class JdkCubeRollLogHttpClient(
    private val config: CubeRollHttpLoggerConfig,
    private val sender: HttpRequestSender = JdkHttpRequestSender()
) : CubeRollLogHttpClient {
    override fun postJson(json: String) {
        val builder = HttpRequest.newBuilder()
            .uri(URI.create(config.backendUrl))
            .timeout(Duration.ofMillis(config.requestTimeoutMillis))
            .header("Content-Type", "application/json")
            .POST(HttpRequest.BodyPublishers.ofString(json))

        if(config.apiKey.isNotEmpty()) {
            builder.header("Authorization", "Bearer ${config.apiKey}")
        }

        val status = sender.send(builder.build())
        if(status !in 200..299) {
            error("Cube log backend returned HTTP $status")
        }
    }
}