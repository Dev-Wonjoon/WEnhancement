package net.wEnhancement.logging

class AsyncHttpCubeRollLogger(
    private val encoder: CubeRollLogJsonEncoder,
    private val httpClient: CubeRollLogHttpClient,
    private val autoFlush: Boolean = true
): CubeRollLogger {
    private val queue = ArrayDeque<CubeRollLogEvent>()
    override fun enqueue(event: CubeRollLogEvent) {
        queue += event
        if(autoFlush) {
            flush()
        }
    }

    fun flush() {
        while(queue.isNotEmpty()) {
            val event = queue.removeFirst()
            try {
                httpClient.postJson(encoder.encode(event))
            } catch(_: Exception) {

            }
        }
    }

    override fun close() {
        flush()
    }
}