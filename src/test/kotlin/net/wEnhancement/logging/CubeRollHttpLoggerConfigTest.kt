package net.wEnhancement.logging

import org.bukkit.configuration.file.YamlConfiguration
import org.junit.jupiter.api.Test
import kotlin.test.assertEquals

class CubeRollHttpLoggerConfigTest {

    @Test
    fun `config value verified`() {
        // given
        val yaml = YamlConfiguration()
        yaml.set("cube-log.enabled", true)
        yaml.set("cube-log.backend-url", "https://example.com/api")
        yaml.set("cube-log.api-key", "secret")
        yaml.set("cube-log.server-name", "server-1")

        // when
        val config = CubeRollHttpLoggerConfig.from(yaml)

        assertEquals(true, config.enabled)
        assertEquals("https://example.com/api", config.backendUrl)
        assertEquals("secret", config.apiKey)
        assertEquals("server-1", config.serverName)
    }
}