package net.wEnhancement.logging

import com.google.gson.JsonObject
import com.google.gson.JsonParser
import net.wEnhancement.potential.PotentialGrade
import net.wEnhancement.potential.PotentialLine
import net.wEnhancement.potential.RolledPotential
import org.junit.jupiter.api.Test
import java.util.UUID
import kotlin.test.assertEquals

class AsyncHttpCubeRollLoggerTest {

    @Test
    fun `enqueue sends encoded json through http client`() {
        // given
        val httpClient = FakeCubeRollLogHttpClient()
        val logger = AsyncHttpCubeRollLogger(
            encoder = CubeRollLogJsonEncoder(),
            httpClient = httpClient
        )

        val event = CubeRollLogEvent(
            eventId = UUID.fromString("00000000-0000-0000-0000-000000000001"),
            playerUuid = UUID.fromString("00000000-0000-0000-0000-00000000002"),
            playerName = "DevWonjoon",
            eventType = CubeRollLogEventType.REROLL_APPLY,
            cubeId = "red_cube",
            cubeBehavior = "REROLL",
            itemType = "WEAPON",
            equipmentMaterial = "DIAMOND_SWORD",
            afterPotential = RolledPotential(
                grade = PotentialGrade.RARE,
                lines = listOf(PotentialLine("attack_damage", 2))
            ),
            consumeAmount = 1,
            serverName = "server-1"
        )

        // when
        logger.enqueue(event)

        // then
        assertEquals(1, httpClient.payloads.size)
        val payload = httpClient.payloads.single()
        val root = com.google.gson.JsonParser.parseString(payload).asJsonObject
        assertEquals("REROLL_APPLY", root["eventType"].asString)
        assertEquals("red_cube", root["cubeId"].asString)
        assertEquals("server-1", root["serverName"].asString)
    }

    @Test
    fun `enqueue does not throw then http client fails`() {
        // given
        val logger = AsyncHttpCubeRollLogger(
            encoder = CubeRollLogJsonEncoder(),
            httpClient = FakeCubeRollLogHttpClient()
        )

        val event = CubeRollLogEvent(
            playerUuid = UUID.fromString("00000000-0000-0000-0000-00000000002"),
            playerName = "DevWonjoon",
            eventType = CubeRollLogEventType.REROLL_APPLY,
        )

        logger.enqueue(event)
    }

    private class FakeCubeRollLogHttpClient : CubeRollLogHttpClient {
        val payloads = mutableListOf<String>()

        override fun postJson(json: String) {
            payloads += json
        }
    }
}