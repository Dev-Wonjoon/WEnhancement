package net.wEnhancement.logging

interface CubeRollLogger : AutoCloseable {
    fun enqueue(event: CubeRollLogEvent)

    override fun close() {}
}