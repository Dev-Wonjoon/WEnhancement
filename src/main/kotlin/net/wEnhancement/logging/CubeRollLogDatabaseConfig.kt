package net.wEnhancement.logging

import net.wEnhancement.WEnhancement

data class CubeRollLogDatabaseConfig(
    val backend: String,
    val sqliteFile: String,
    val enabled: Boolean,
    val jdbcUrl: String,
    val username: String,
    val password: String,
    val table: String,
    val poolSize: Int,
    val batchSize: Int,
    val maxQueueSize: Int,
    val flushIntervalMillis: Long,
    val shutdownFlushTimeoutMillis: Long,
    val serverName: String?
) {
    companion object {
        fun from(plugin: WEnhancement): CubeRollLogDatabaseConfig {
            val config = plugin.config
            return CubeRollLogDatabaseConfig(
                backend = config.getString("database.logging.backend", "mysql") ?: "mysql",
                sqliteFile = config.getString("database.logging.sqlite-file", "cube-roll-logs-test.db") ?: "cube-roll-logs-test.db",
                enabled = config.getBoolean("database.logging.enabled", false),
                jdbcUrl = config.getString("database.logging.jdbc-url", "") ?: "",
                username = config.getString("database.logging.username", "") ?: "",
                password = config.getString("database.logging.password", "") ?: "",
                table = config.getString("database.logging.table", "cube_roll_logs") ?: "cube_roll_logs",
                poolSize = config.getInt("database.logging.pool-size", 3).coerceAtLeast(1),
                batchSize = config.getInt("database.logging.batch-size", 100).coerceAtLeast(1),
                maxQueueSize = config.getInt("database.logging.max-queue-size", 10000).coerceAtLeast(1),
                flushIntervalMillis = config.getLong("database.logging.flush-interval-ticks", 200L).coerceAtLeast(20L) * 50L,
                shutdownFlushTimeoutMillis = config.getLong("database.logging.shutdown-flush-timeout-millis", 5000L).coerceAtLeast(1000L),
                serverName = config.getString("database.logging.server-name")
            )
        }
    }
}
