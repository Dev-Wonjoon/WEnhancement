package net.wEnhancement.logging

import com.google.gson.JsonParser
import net.wEnhancement.potential.PotentialGrade
import net.wEnhancement.potential.PotentialLine
import net.wEnhancement.potential.RolledPotential
import org.junit.jupiter.api.Test
import java.util.UUID
import kotlin.test.assertEquals

class CubeRollLogJsonEncoderTest {

    @Test
    fun `encode reroll event as backend json payload`() {
        // given
        val event = CubeRollLogEvent(
            eventId = UUID.fromString("00000000-0000-0000-0000-000000000001"),
            playerUuid = UUID.fromString("00000000-0000-0000-0000-000000000002"),
            playerName = "DevWonjoon",
            eventType = CubeRollLogEventType.REROLL_APPLY,
            cubeId = "red_cube",
            cubeBehavior = "REROLL",
            itemType = "WEAPON",
            equipmentMaterial = "DIAMOND_SWORD",
            beforePotential = RolledPotential(
                grade = PotentialGrade.RARE,
                lines = listOf(PotentialLine("attack_damage", 1))
            ),
            afterPotential = RolledPotential(
                grade = PotentialGrade.RARE,
                lines = listOf(PotentialLine("attack_damage", 2))
            ),
            consumeAmount = 1,
            serverName = "server-1"
        )

        // when
        val json = CubeRollLogJsonEncoder().encode(event)
        val root = JsonParser.parseString(json).asJsonObject

        // then
        assertEquals("00000000-0000-0000-0000-000000000001", root["eventId"].asString)
        assertEquals("server-1", root["serverName"].asString)
        assertEquals("REROLL_APPLY", root["eventType"].asString)
        assertEquals("red_cube", root["cubeId"].asString)
        assertEquals("DIAMOND_SWORD", root["equipmentMaterial"].asString)
        assertEquals(1, root["consumeAmount"].asInt)

        val before = root["beforePotential"].asJsonObject
        assertEquals("RARE", before["grade"].asString)
        assertEquals("attack_damage", before["lines"].asJsonArray[0].asJsonObject["optionId"].asString)
        assertEquals(1, before["lines"].asJsonArray[0].asJsonObject["value"].asInt)

        val after = root["afterPotential"].asJsonObject
        assertEquals("RARE", after["grade"].asString)
        assertEquals("attack_damage", after["lines"].asJsonArray[0].asJsonObject["optionId"].asString)
        assertEquals(2, after["lines"].asJsonArray[0].asJsonObject["value"].asInt)
    }
}