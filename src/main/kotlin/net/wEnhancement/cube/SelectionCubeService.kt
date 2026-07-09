package net.wEnhancement.cube

import net.wEnhancement.logging.CubeRollLogEventType
import net.wEnhancement.logging.CubeRollLogSnapshot
import net.wEnhancement.options.ItemType
import net.wEnhancement.potential.PendingCubeSelection
import net.wEnhancement.potential.PotentialGrade
import net.wEnhancement.potential.RolledPotential

class SelectionCubeService(
    private val finalGradeRoller: (CubeDefinition, PotentialGrade) -> PotentialGrade,
    private val potentialRoller: (PotentialGrade, ItemType, Int) -> RolledPotential?
) {
    fun generateCandidate(input: SelectionCubeCandidateInput): SelectionCubeCandidateResult {
        val basePotential = input.basePotential
            ?: return SelectionCubeCandidateResult.NoPotential

        if(!input.cube.canUseOnGrade(basePotential.grade)) {
            return SelectionCubeCandidateResult.CubeCannotUseOnGrade
        }

        val itemType = input.itemType
            ?: return SelectionCubeCandidateResult.UnsupportedItemType

        if(!input.hasEnoughCubes) {
            return SelectionCubeCandidateResult.NotEnoughCubes
        }

        val finalGrade = finalGradeRoller(input.cube, basePotential.grade)
        val candidatePotential = potentialRoller(
            finalGrade,
            itemType,
            basePotential.lines.size
        ) ?: return SelectionCubeCandidateResult.NoAvailableOptions

        val pending = PendingCubeSelection(
            cubeId = input.cube.id,
            cubeBehavior = input.cube.behavior.name,
            oldPotential = basePotential,
            newPotential = candidatePotential
        )

        return SelectionCubeCandidateResult.Success(
            pending = pending,
            itemType = itemType,
            consumeAmount = input.cube.consume,
            gradeUp = finalGrade != basePotential.grade,
            logSnapshot = CubeRollLogSnapshot(
                eventType = input.logEventType,
                cubeId = input.cube.id,
                cubeBehavior = input.cube.behavior.name,
                itemType = itemType.name,
                equipmentMaterial = input.equipmentMaterial,
                beforePotential = basePotential,
                candidatePotential = candidatePotential,
                consumeAmount = input.cube.consume,
            )
        )
    }

    fun select(input: SelectionCubeSelectInput): SelectionCubeSelectResult {
        val selectedPotential = when(input.choice) {
            SelectionCubeChoice.KEEP_OLD -> input.pending.oldPotential
            SelectionCubeChoice.APPLY_NEW -> input.pending.newPotential
        }

        val eventType = when(input.choice) {
            SelectionCubeChoice.KEEP_OLD -> CubeRollLogEventType.SELECTION_KEEP_OLD
            SelectionCubeChoice.APPLY_NEW -> CubeRollLogEventType.SELECTION_APPLY_NEW
        }

        return SelectionCubeSelectResult.Success(
            selectedPotential = selectedPotential,
            logSnapshot = CubeRollLogSnapshot(
                eventType = eventType,
                cubeId = input.cube.id,
                cubeBehavior = input.cube.behavior.name,
                itemType = input.itemType?.name,
                equipmentMaterial = input.equipmentMaterial,
                beforePotential = input.pending.oldPotential,
                candidatePotential = input.pending.newPotential,
                afterPotential = selectedPotential,
            )
        )
    }
}

data class SelectionCubeCandidateInput(
    val cube: CubeDefinition,
    val basePotential: RolledPotential?,
    val itemType: ItemType?,
    val hasEnoughCubes: Boolean,
    val logEventType: CubeRollLogEventType,
    val equipmentMaterial: String
)

sealed interface SelectionCubeCandidateResult {
    data object NoPotential : SelectionCubeCandidateResult
    data object CubeCannotUseOnGrade : SelectionCubeCandidateResult
    data object UnsupportedItemType: SelectionCubeCandidateResult
    data object NotEnoughCubes : SelectionCubeCandidateResult
    data object NoAvailableOptions: SelectionCubeCandidateResult

    data class Success(
        val pending: PendingCubeSelection,
        val itemType: ItemType,
        val consumeAmount: Int,
        val gradeUp: Boolean,
        val logSnapshot: CubeRollLogSnapshot
    ) : SelectionCubeCandidateResult
}

enum class SelectionCubeChoice {
    KEEP_OLD,
    APPLY_NEW
}

data class SelectionCubeSelectInput(
    val cube: CubeDefinition,
    val pending: PendingCubeSelection,
    val choice: SelectionCubeChoice,
    val itemType: ItemType?,
    val equipmentMaterial: String,
)

sealed interface SelectionCubeSelectResult {
    data class Success(
        val selectedPotential: RolledPotential,
        val logSnapshot: CubeRollLogSnapshot,
    ) : SelectionCubeSelectResult
}
