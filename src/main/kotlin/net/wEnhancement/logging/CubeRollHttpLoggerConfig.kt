package net.wEnhancement.logging

import org.bukkit.configuration.file.FileConfiguration

data class CubeRollHttpLoggerConfig(
    val enabled: Boolean,
    val backendUrl: String,
    val apiKey: String,
    val serverName: String?,
    val queueSize: Int,
    val batchSize: Int,
    val flushIntervalTicks: Long,
    val requestTimeoutMillis: Long,
    val maxAttempts: Int,
    val backoffMillis: Long
) {
    companion object {
        fun from(config: FileConfiguration): CubeRollHttpLoggerConfig {
            return CubeRollHttpLoggerConfig(
                enabled = config.getBoolean("cube-log.enabled", false),
                backendUrl = config.getString("cube-log.backend-url", "") ?: "",
                apiKey = config.getString("cube-log.api-key", "") ?: "",
                serverName = config.getString("cube-log.server-name"),
                queueSize = config.getInt("cube-log.queue-size", 10000).coerceAtLeast(1),
                batchSize = config.getInt("cube-log.batch-size", 100).coerceAtLeast(1),
                flushIntervalTicks = config.getLong("cube-log.flush-interval-ticks", 200L).coerceAtLeast(1L),
                requestTimeoutMillis = config.getLong("cube-log.request-timeout-millis", 3000L).coerceAtLeast(100L),
                maxAttempts = config.getInt("cube-log.retry.max-attempts", 3).coerceAtLeast(1),
                backoffMillis = config.getLong("cube-log.retry.backoff-millis", 500L).coerceAtLeast(0L)
            )
        }
    }
}
