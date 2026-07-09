package net.wEnhancement.cube

import net.wEnhancement.logging.CubeRollLogEventType
import net.wEnhancement.logging.CubeRollLogSnapshot
import net.wEnhancement.options.ItemType
import net.wEnhancement.potential.PotentialGrade
import net.wEnhancement.potential.RolledPotential

class RerollCubeService(
    private val finalGradeRoller: (CubeDefinition, PotentialGrade) -> PotentialGrade,
    private val potentialRoller: (PotentialGrade, ItemType, Int) -> RolledPotential?
) {
    fun reroll(input: RerollCubeInput): RerollCubeResult {
        if(input.hasPendingSelection) {
            return RerollCubeResult.PendingSelectionExists
        }

        val currentPotential = input.currentPotential
            ?: return RerollCubeResult.NoPotential

        if(!input.cube.canUseOnGrade(currentPotential.grade)) {
            return RerollCubeResult.CubeCannotUseOnGrade
        }

        val itemType = input.itemType
            ?: return RerollCubeResult.UnsupportedItemType

        if(!input.hasEnoughCubes) {
            return RerollCubeResult.NotEnoughCubes
        }

        val finalGrade = finalGradeRoller(input.cube, currentPotential.grade)
        val newPotential = potentialRoller(
            finalGrade,
            itemType,
            currentPotential.lines.size
        ) ?: return RerollCubeResult.NoAvailableOptions

        return RerollCubeResult.Success(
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

data class RerollCubeInput(
    val cube: CubeDefinition,
    val currentPotential: RolledPotential?,
    val hasPendingSelection: Boolean,
    val itemType: ItemType?,
    val hasEnoughCubes: Boolean,
    val equipmentMaterial: String
)

sealed interface RerollCubeResult {
    data object PendingSelectionExists : RerollCubeResult
    data object NoPotential : RerollCubeResult
    data object CubeCannotUseOnGrade : RerollCubeResult
    data object UnsupportedItemType : RerollCubeResult
    data object NotEnoughCubes : RerollCubeResult
    data object NoAvailableOptions : RerollCubeResult

    data class Success(
        val beforePotential: RolledPotential,
        val afterPotential: RolledPotential,
        val itemType: ItemType,
        val consumeAmount: Int,
        val gradeUp: Boolean,
        val logSnapshot: CubeRollLogSnapshot,
    ) : RerollCubeResult
}
