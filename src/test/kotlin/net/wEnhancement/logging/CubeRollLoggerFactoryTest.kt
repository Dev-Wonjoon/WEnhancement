package net.wEnhancement.logging

import org.bukkit.configuration.file.YamlConfiguration
import org.junit.jupiter.api.Test
import kotlin.test.assertSame

class CubeRollLoggerFactoryTest {

    @Test
    fun `create returns noop logger then disabled`() {
        // given
        val config = CubeRollHttpLoggerConfig(
            enabled = false,
            backendUrl = "https://example.com/api/cube-events",
            apiKey = "server-1",
            serverName = "server-1",
            queueSize = 10000,
            batchSize = 100,
            flushIntervalTicks = 200,
            requestTimeoutMillis = 3000,
            maxAttempts = 3,
            backoffMillis = 500
        )

        // when
        val logger = CubeRollLoggerFactory.create(config)

        // then
        assertSame(NoopCubeRollLogger, logger)
    }
}