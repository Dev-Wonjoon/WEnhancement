package net.wEnhancement.cube

import net.wEnhancement.logging.CubeRollLogEventType
import net.wEnhancement.logging.CubeRollLogSnapshot
import net.wEnhancement.options.ItemType
import net.wEnhancement.potential.PotentialGrade
import net.wEnhancement.potential.RolledPotential

class RerollCubeActionService(
    private val finalGradeRoller: (CubeDefinition, PotentialGrade) -> PotentialGrade,
    private val potentialRoller: (PotentialGrade, ItemType, Int) -> RolledPotential?
) {
    fun reroll(input: RerollCubeActionInput): RerollCubeActionResult {
        if(input.hasPendingSelection) {
            return RerollCubeActionResult.PendingSelectionExists
        }

        val currentPotential = input.currentPotential
            ?: return RerollCubeActionResult.NoPotential

        if(!input.cube.canUseOnGrade(currentPotential.grade)) {
            return RerollCubeActionResult.CubeCannotUseOnGrade
        }

        val itemType = input.itemType
            ?: return RerollCubeActionResult.UnsupportedItemType

        if(!input.hasEnoughCubes) {
            return RerollCubeActionResult.NotEnoughCubes
        }

        val finalGrade = finalGradeRoller(input.cube, currentPotential.grade)
        val newPotential = potentialRoller(
            finalGrade,
            itemType,
            currentPotential.lines.size
        ) ?: return RerollCubeActionResult.NoAvailableOptions

        return RerollCubeActionResult.Success(
            beforePotential = currentPotential,
            afterPotential = newPotential,
            itemType = itemType,
            consumeAmount = input.cube.consume,
            gradeUp = finalGrade != currentPotential.grade,
            logSnapshot = CubeRollLogSnapshot(
                eventType = CubeRollLogEventType.REROLL_APPLY,
                cubeId = input.cube.id,
                cubeBehavior = input.cube.behavior.name,
                itemType = itemType.name,
                equipmentMaterial = input.equipmentMaterial,
                beforePotential = currentPotential,
                afterPotential = newPotential,
                consumeAmount = input.cube.consume,
            )
        )
    }

}

data class RerollCubeActionInput(
    val cube: CubeDefinition,
    val currentPotential: RolledPotential?,
    val hasPendingSelection: Boolean,
    val itemType: ItemType?,
    val hasEnoughCubes: Boolean,
    val equipmentMaterial: String
)

sealed interface RerollCubeActionResult {
    data object PendingSelectionExists : RerollCubeActionResult
    data object NoPotential : RerollCubeActionResult
    data object CubeCannotUseOnGrade : RerollCubeActionResult
    data object UnsupportedItemType : RerollCubeActionResult
    data object NotEnoughCubes : RerollCubeActionResult
    data object NoAvailableOptions : RerollCubeActionResult

    data class Success(
        val beforePotential: RolledPotential,
        val afterPotential: RolledPotential,
        val itemType: ItemType,
        val consumeAmount: Int,
        val gradeUp: Boolean,
        val logSnapshot: CubeRollLogSnapshot,
    ) : RerollCubeActionResult
}
