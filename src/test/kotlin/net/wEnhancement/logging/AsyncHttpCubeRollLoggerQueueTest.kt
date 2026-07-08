package net.wEnhancement.logging

import com.google.gson.JsonParser
import net.wEnhancement.potential.PotentialGrade
import net.wEnhancement.potential.PotentialLine
import net.wEnhancement.potential.RolledPotential
import org.junit.jupiter.api.Test
import java.util.UUID
import kotlin.test.assertEquals

class AsyncHttpCubeRollLoggerQueueTest {

    @Test
    fun `enqueue queues event until flush`() {
        //given
        val httpClient = FakeCubeRollLogHttpClient()
        val logger = AsyncHttpCubeRollLogger(
            encoder = CubeRollLogJsonEncoder(),
            httpClient = httpClient,
            autoFlush = false
        )

        val event = sampleEvent()


        // when
        logger.enqueue(event)

        // then
        assertEquals(0, httpClient.payloads.size)

        // when
        logger.flush()

        // then
        assertEquals(1, httpClient.payloads.size)

    }

    @Test
    fun `flush sends queued events in order`() {
        // given
        val httpClient = FakeCubeRollLogHttpClient()
        val logger = AsyncHttpCubeRollLogger(
            encoder = CubeRollLogJsonEncoder(),
            httpClient = httpClient,
            autoFlush = true
        )

        val first = sampleEvent("00000000-0000-0000-0000-000000000001", "red_cube")
        val second = sampleEvent("00000000-0000-0000-0000-000000000002", "black_cube")

        // when
        logger.enqueue(first)
        logger.enqueue(second)
        logger.flush()

        // then
        assertEquals(2, httpClient.payloads.size)
        assertEquals("red_cube", parseCubeId(httpClient.payloads[0]))
        assertEquals("black_cube", parseCubeId(httpClient.payloads[1]))
    }

    @Test
    fun `flush continues when one event fails`() {
        // given
        val httpClient = FailsFirstCubeRollLogHttpClient()
        val logger = AsyncHttpCubeRollLogger(
            encoder = CubeRollLogJsonEncoder(),
            httpClient = httpClient,
            autoFlush = false
        )

        logger.enqueue(sampleEvent("00000000-0000-0000-0000-000000000001", "red_cube"))
        logger.enqueue(sampleEvent("00000000-0000-0000-0000-000000000002", "black_cube"))

        // when
        logger.flush()

        // then
        assertEquals(2, httpClient.attempts)
        assertEquals(1, httpClient.payloads.size)
        assertEquals("black_cube", parseCubeId(httpClient.payloads.single()))
    }

    private fun sampleEvent(
        eventId: String = "00000000-0000-0000-0000-000000000001",
        cubeId: String = "red_cube"
    ): CubeRollLogEvent {
        return CubeRollLogEvent(
            eventId = UUID.fromString(eventId),
            playerUuid = UUID.fromString("00000000-0000-0000-0000-000000000010"),
            playerName = "DevWonjoon",
            eventType = CubeRollLogEventType.REROLL_APPLY,
            cubeId = cubeId,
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
    }

    private fun parseCubeId(json: String): String {
        return JsonParser
            .parseString(json)
            .asJsonObject["cubeId"]
            .asString
    }

    private class FakeCubeRollLogHttpClient : CubeRollLogHttpClient {
        val payloads = mutableListOf<String>()

        override fun postJson(json: String) {
            payloads += json
        }
    }

    private class FailsFirstCubeRollLogHttpClient : CubeRollLogHttpClient {
        var attempts = 0
        val payloads = mutableListOf<String>()

        override fun postJson(json: String) {
            attempts += 1
            if(attempts == 1) {
                error("backend down")
            }

            payloads += json
        }
    }
}