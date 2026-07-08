package net.wEnhancement.cube

import net.wEnhancement.options.ItemType
import net.wEnhancement.potential.PotentialGrade
import net.wEnhancement.potential.RolledPotential

class RerollCubeUseCase(
    private val finalGradeRoller: (CubeDefinition, PotentialGrade) -> PotentialGrade,
    private val potentialRoller: (PotentialGrade, ItemType, Int) -> RolledPotential?
) {
    fun reroll(
        cube: CubeDefinition,
        currentPotential: RolledPotential,
        itemType: ItemType
    ): RerollCubeResult {
        if(!cube.canUseOnGrade(currentPotential.grade)) {
            return RerollCubeResult.CubeCannotUseOnGrade
        }

        val finalGrade = finalGradeRoller(cube, currentPotential.grade)
        val newPotential = potentialRoller(
            finalGrade,
            itemType,
            currentPotential.lines.size
        ) ?: return RerollCubeResult.NoAvailableOptions

        return RerollCubeResult.Success(
            beforePotential = currentPotential,
            afterPotential = newPotential,
            consumeAmount = cube.consume,
            gradeUp = finalGrade != currentPotential.grade
        )
    }
}

sealed interface RerollCubeResult {
    data object CubeCannotUseOnGrade : RerollCubeResult
    data object NoAvailableOptions: RerollCubeResult

    data class Success(
        val beforePotential: RolledPotential,
        val afterPotential: RolledPotential,
        val consumeAmount: Int,
        val gradeUp: Boolean
    ): RerollCubeResult
}
