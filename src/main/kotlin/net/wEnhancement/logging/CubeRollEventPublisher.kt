package net.wEnhancement.logging

import java.util.logging.Logger

class CubeRollEventPublisher(
    private val cubeRollLogger: CubeRollLogger,
    private val logger: Logger
) {
    fun publish(event: CubeRollLogEvent) {
        runCatching {
            cubeRollLogger.enqueue(event)
        }.onFailure { error ->
            logger.warning("Failed to enqueue cube roll log: ${error.message}")
        }
    }

}