package net.wEnhancement.logging

object NoopCubeRollLogger : CubeRollLogger {
    override fun enqueue(event: CubeRollLogEvent) = Unit
}