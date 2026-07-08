package net.wEnhancement.logging

import java.net.http.HttpClient
import java.net.http.HttpRequest
import java.net.http.HttpResponse

interface HttpRequestSender {
    fun send(request: HttpRequest): Int
}

class JdkHttpRequestSender(
    private val client: HttpClient = HttpClient.newHttpClient()
): HttpRequestSender {
    override fun send(request: HttpRequest): Int {
        val response = client.send(request, HttpResponse.BodyHandlers.discarding())
        return response.statusCode()
    }
}