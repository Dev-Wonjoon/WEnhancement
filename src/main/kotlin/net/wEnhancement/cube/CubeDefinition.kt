package net.wEnhancement.cube

import net.wEnhancement.potential.PotentialGrade
import net.wEnhancement.util.ConfiguredItem

data class CubeDefinition(
    val id: String,
    val item: ConfiguredItem,
    val display: String,
    val behavior: CubeBehavior,
    val consume: Int,
    val allowInitialRoll: Boolean,
    val allowedGrades: Set<PotentialGrade>,
    val gradeUpChances: Map<PotentialGrade, Double>,
    val forceSelectionGui: Boolean,
    val persistPending: Boolean,
    val maxLockedLines: Int,
    val lockCosts: Map<Int, Int>,

) {
    fun canUseOnGrade(grade: PotentialGrade): Boolean {
        return allowedGrades.contains(grade)
    }

    fun getLockingCubeConsumeAmount(lockedLines: Int): Int {
        return lockCosts[lockedLines] ?: consume
    }
}
