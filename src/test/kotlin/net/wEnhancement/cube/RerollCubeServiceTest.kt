package net.wEnhancement.cube

import net.wEnhancement.options.ItemType
import net.wEnhancement.potential.PotentialGrade
import net.wEnhancement.potential.PotentialLine
import net.wEnhancement.potential.RolledPotential
import net.wEnhancement.util.ConfiguredItem
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs

class RerollCubeServiceTest {

    @Test
    fun `reroll returns success with rolled potential`() {
        // given
        val current = RolledPotential(
            grade = PotentialGrade.RARE,
            lines = listOf(PotentialLine("attack_damage", 1))
        )

        val rolled = RolledPotential(
            grade = PotentialGrade.EPIC,
            lines = listOf(PotentialLine("attack_damage", 3))
        )

        val cube = cubeDefinition(
            id = "red_cube",
            behavior = CubeBehavior.REROLL,
            consume = 1,
            allowedGrades = setOf(PotentialGrade.RARE, PotentialGrade.EPIC),
            gradeUpChances = mapOf(PotentialGrade.RARE to 1.0),
        )

        val service = RerollCubeService(
            finalGradeRoller = { _, _ -> PotentialGrade.EPIC },
            potentialRoller = { grade, itemType, lineCount ->
                assertEquals(PotentialGrade.EPIC, grade)
                assertEquals(ItemType.WEAPON, itemType)
                assertEquals(1, lineCount)
                rolled
            }
        )

        // when
        val result = service.reroll(
            RerollCubeInput(
                cube = cube,
                currentPotential = current,
                hasPendingSelection = false,
                itemType = ItemType.WEAPON,
                hasEnoughCubes = true,
                equipmentMaterial = "DIAMOND_SWORD",
            )
        )

        // then
        val success = assertIs<RerollCubeResult.Success>(result)
        assertEquals(current, success.beforePotential)
        assertEquals(rolled, success.afterPotential)
        assertEquals(1, success.consumeAmount)
        assertEquals(true, success.gradeUp)
    }

    @Test
    fun `reroll fails when cube cannot be used on current grade`() {
        //given
        val current = RolledPotential(
            grade = PotentialGrade.LEGENDARY,
            lines = listOf(PotentialLine("attack_damage", 1))
        )

        val cube = cubeDefinition(
            id = "red_cube",
            behavior = CubeBehavior.REROLL,
            consume = 1,
            allowedGrades = setOf(PotentialGrade.RARE),
            gradeUpChances = emptyMap()
        )

        val service = RerollCubeService(
            finalGradeRoller = { _, currentGrade -> currentGrade },
            potentialRoller = { _, _, _ -> error("should not roll") }
        )

        // when
        val result = service.reroll(
            RerollCubeInput(
                cube = cube,
                currentPotential = current,
                hasPendingSelection = false,
                itemType = ItemType.WEAPON,
                hasEnoughCubes = true,
                equipmentMaterial = "DIAMOND_SWORD",
            )
        )

        // then
        assertEquals(RerollCubeResult.CubeCannotUseOnGrade, result)
    }

    @Test
    fun `reroll fails then potential roller returns null`() {
        // given
        val current = RolledPotential(
            grade = PotentialGrade.RARE,
            lines = listOf(PotentialLine("attack_damage", 1))
        )

        val cube = cubeDefinition(
            id = "red_cube",
            behavior = CubeBehavior.REROLL,
            consume = 1,
            allowedGrades = setOf(PotentialGrade.RARE),
            gradeUpChances = emptyMap()
        )

        val service = RerollCubeService(
            finalGradeRoller = { _, currentGrade -> currentGrade },
            potentialRoller = { _, _, _ -> null }
        )

        // when
        val result = service.reroll(
            RerollCubeInput(
                cube = cube,
                currentPotential = current,
                hasPendingSelection = false,
                itemType = ItemType.WEAPON,
                hasEnoughCubes = true,
                equipmentMaterial = "DIAMOND_SWORD",
            )
        )

        // then
        assertEquals(RerollCubeResult.NoAvailableOptions, result)
    }

    private fun cubeDefinition(
        id: String = "red_cube",
        behavior: CubeBehavior = CubeBehavior.REROLL,
        consume: Int = 1,
        allowedGrades: Set<PotentialGrade>,
        gradeUpChances: Map<PotentialGrade, Double> = emptyMap(),
    ): CubeDefinition {
        return CubeDefinition(
            id = id,
            item = ConfiguredItem(
                material = "player_head",
                name = null,
                lore = emptyList(),
                customModelData = null,
                head = null
            ),
            display = id,
            behavior = behavior,
            consume = consume,
            allowInitialRoll = false,
            allowedGrades = allowedGrades,
            gradeUpChances = gradeUpChances,
            forceSelectionGui = false,
            persistPending = false,
            maxLockedLines = 0,
            lockCosts = emptyMap()
        )
    }
}
