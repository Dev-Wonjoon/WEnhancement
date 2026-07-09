package net.wEnhancement.cube

import net.wEnhancement.logging.CubeRollLogEventType
import net.wEnhancement.options.ItemType
import net.wEnhancement.potential.PotentialGrade
import net.wEnhancement.potential.PotentialLine
import net.wEnhancement.potential.RolledPotential
import net.wEnhancement.util.ConfiguredItem
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs

class SelectionCubeServiceTest {

    @Test
    fun `generate candidate returns success with pending selection`() {
        val current = RolledPotential(
            grade = PotentialGrade.RARE,
            lines = listOf(PotentialLine("attack_damage", 1))
        )
        val candidate = RolledPotential(
            grade = PotentialGrade.EPIC,
            lines = listOf(PotentialLine("attack_damage", 3))
        )

        val service = SelectionCubeService(
            finalGradeRoller = { _, currentGrade ->
                assertEquals(PotentialGrade.RARE, currentGrade)
                PotentialGrade.EPIC
            },
            potentialRoller = { grade, itemType, lineCount ->
                assertEquals(PotentialGrade.EPIC, grade)
                assertEquals(ItemType.WEAPON, itemType)
                assertEquals(1, lineCount)
                candidate
            }
        )

        val result = service.generateCandidate(
            SelectionCubeCandidateInput(
                cube = testCube(allowedGrades = setOf(PotentialGrade.RARE)),
                basePotential = current,
                itemType = ItemType.WEAPON,
                hasEnoughCubes = true,
                logEventType = CubeRollLogEventType.SELECTION_GENERATED,
                equipmentMaterial = "DIAMOND_SWORD"
            )
        )

        val success = assertIs<SelectionCubeCandidateResult.Success>(result)
        assertEquals(current, success.pending.oldPotential)
        assertEquals(candidate, success.pending.newPotential)
        assertEquals("black_cube", success.pending.cubeId)
        assertEquals(CubeBehavior.SELECTION.name, success.pending.cubeBehavior)
        assertEquals(ItemType.WEAPON, success.itemType)
        assertEquals(1, success.consumeAmount)
        assertEquals(true, success.gradeUp)
    }

    @Test
    fun `generate candidate fails when base potential is missing`() {
        val result = testService().generateCandidate(
            SelectionCubeCandidateInput(
                cube = testCube(allowedGrades = setOf(PotentialGrade.RARE)),
                basePotential = null,
                itemType = ItemType.WEAPON,
                hasEnoughCubes = true,
                logEventType = CubeRollLogEventType.SELECTION_GENERATED,
                equipmentMaterial = "DIAMOND_SWORD"
            )
        )

        assertEquals(SelectionCubeCandidateResult.NoPotential, result)
    }

    @Test
    fun `generate candidate fails when cube cannot be used on grade`() {
        val result = testService().generateCandidate(
            SelectionCubeCandidateInput(
                cube = testCube(allowedGrades = setOf(PotentialGrade.RARE)),
                basePotential = potential(PotentialGrade.LEGENDARY),
                itemType = ItemType.WEAPON,
                hasEnoughCubes = true,
                logEventType = CubeRollLogEventType.SELECTION_GENERATED,
                equipmentMaterial = "DIAMOND_SWORD"
            )
        )

        assertEquals(SelectionCubeCandidateResult.CubeCannotUseOnGrade, result)
    }

    @Test
    fun `generate candidate fails when item type is unsupported`() {
        val result = testService().generateCandidate(
            SelectionCubeCandidateInput(
                cube = testCube(allowedGrades = setOf(PotentialGrade.RARE)),
                basePotential = potential(PotentialGrade.RARE),
                itemType = null,
                hasEnoughCubes = true,
                logEventType = CubeRollLogEventType.SELECTION_GENERATED,
                equipmentMaterial = "DIAMOND_SWORD"
            )
        )

        assertEquals(SelectionCubeCandidateResult.UnsupportedItemType, result)
    }

    @Test
    fun `generate candidate fails when cube amount is not enough`() {
        val result = testService().generateCandidate(
            SelectionCubeCandidateInput(
                cube = testCube(allowedGrades = setOf(PotentialGrade.RARE)),
                basePotential = potential(PotentialGrade.RARE),
                itemType = ItemType.WEAPON,
                hasEnoughCubes = false,
                logEventType = CubeRollLogEventType.SELECTION_GENERATED,
                equipmentMaterial = "DIAMOND_SWORD"
            )
        )

        assertEquals(SelectionCubeCandidateResult.NotEnoughCubes, result)
    }

    @Test
    fun `generate candidate fails when potential roller returns null`() {
        val service = SelectionCubeService(
            finalGradeRoller = { _, currentGrade -> currentGrade },
            potentialRoller = { _, _, _ -> null }
        )

        val result = service.generateCandidate(
            SelectionCubeCandidateInput(
                cube = testCube(allowedGrades = setOf(PotentialGrade.RARE)),
                basePotential = potential(PotentialGrade.RARE),
                itemType = ItemType.WEAPON,
                hasEnoughCubes = true,
                logEventType = CubeRollLogEventType.SELECTION_GENERATED,
                equipmentMaterial = "DIAMOND_SWORD"
            )
        )

        assertEquals(SelectionCubeCandidateResult.NoAvailableOptions, result)
    }

    private fun testService(): SelectionCubeService {
        return SelectionCubeService(
            finalGradeRoller = { _, currentGrade -> currentGrade },
            potentialRoller = { grade, _, _ ->
                RolledPotential(
                    grade = grade,
                    lines = listOf(PotentialLine("attack_damage", 2))
                )
            }
        )
    }

    private fun potential(grade: PotentialGrade): RolledPotential {
        return RolledPotential(
            grade = grade,
            lines = listOf(PotentialLine("attack_damage", 1))
        )
    }

    private fun testCube(
        allowedGrades: Set<PotentialGrade>
    ): CubeDefinition {
        return CubeDefinition(
            id = "black_cube",
            item = ConfiguredItem(
                material = "player_head",
                name = null,
                lore = emptyList(),
                customModelData = null,
                head = null
            ),
            display = "Black Cube",
            behavior = CubeBehavior.SELECTION,
            consume = 1,
            allowInitialRoll = false,
            allowedGrades = allowedGrades,
            gradeUpChances = emptyMap(),
            forceSelectionGui = true,
            persistPending = true,
            maxLockedLines = 0,
            lockCosts = emptyMap()
        )
    }
}
