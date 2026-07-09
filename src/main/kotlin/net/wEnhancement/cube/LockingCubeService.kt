package net.wEnhancement.cube

import net.wEnhancement.logging.CubeRollLogEventType
import net.wEnhancement.logging.CubeRollLogSnapshot
import net.wEnhancement.options.ItemType
import net.wEnhancement.potential.PotentialGrade
import net.wEnhancement.potential.RolledPotential

class LockingCubeService(
    private val finalGradeRoller: (CubeDefinition, PotentialGrade) -> PotentialGrade,
    private val potentialRoller: (RolledPotential, ItemType, Set<Int>) -> RolledPotential?,
) {
    fun reroll(input: LockingCubeInput): LockingCubeResult {
        if (input.hasPendingSelection) {
            return LockingCubeResult.PendingSelectionExists
        }

        val currentPotential = input.currentPotential
            ?: return LockingCubeResult.NoPotential

        if (!input.cube.canUseOnGrade(currentPotential.grade)) {
            return LockingCubeResult.CubeCannotUseOnGrade
        }

        val lockedLineIndexes = input.lockedLineIndexes
            .filter { index -> index in currentPotential.lines.indices }
            .toSet()

        if (lockedLineIndexes.size >= currentPotential.lines.size) {
            return LockingCubeResult.AllLinesLocked
        }

        val itemType = input.itemType
            ?: return LockingCubeResult.UnsupportedItemType

        val consumeAmount = input.cube.getLockingCubeConsumeAmount(lockedLineIndexes.size)
        if (!input.hasEnoughCubes) {
            return LockingCubeResult.NotEnoughCubes
        }

        val finalGrade = finalGradeRoller(input.cube, currentPotential.grade)
        val basePotential = currentPotential.copy(grade = finalGrade)
        val newPotential = potentialRoller(basePotential, itemType, lockedLineIndexes)
            ?: return LockingCubeResult.NoAvailableOptions

        return LockingCubeResult.Success(
            beforePotential = currentPotential,
            afterPotential = newPotential,
            lockedLineIndexes = lockedLineIndexes,
            consumeAmount = consumeAmount,
            gradeUp = finalGrade != currentPotential.grade,
            logSnapshot = CubeRollLogSnapshot(
                eventType = CubeRollLogEventType.LOCKING_APPLY,
                cubeId = input.cube.id,
                cubeBehavior = input.cube.behavior.name,
                itemType = itemType.name,
                equipmentMaterial = input.equipmentMaterial,
                beforePotential = currentPotential,
                afterPotential = newPotential,
                consumeAmount = consumeAmount,
                lockedLines = lockedLineIndexes.size,
            )
        )
    }

    fun toggleLockedLine(input: LockingLineToggleInput): LockingLineToggleResult {
        if (input.lineIndex !in input.currentPotential.lines.indices) {
            return LockingLineToggleResult.LineDoesNotExist
        }

        val lockedLineIndexes = input.lockedLineIndexes.toMutableSet()
        if (input.lineIndex in lockedLineIndexes) {
            lockedLineIndexes.remove(input.lineIndex)
            return LockingLineToggleResult.Success(lockedLineIndexes)
        }

        if (lockedLineIndexes.size >= input.cube.maxLockedLines) {
            return LockingLineToggleResult.TooManyLockedLines
        }

        if (lockedLineIndexes.size + 1 >= input.currentPotential.lines.size) {
            return LockingLineToggleResult.AllLinesLocked
        }

        lockedLineIndexes.add(input.lineIndex)
        return LockingLineToggleResult.Success(lockedLineIndexes)
    }
}

data class LockingCubeInput(
    val cube: CubeDefinition,
    val currentPotential: RolledPotential?,
    val hasPendingSelection: Boolean,
    val itemType: ItemType?,
    val lockedLineIndexes: Set<Int>,
    val hasEnoughCubes: Boolean,
    val equipmentMaterial: String,
)

sealed interface LockingCubeResult {
    data object PendingSelectionExists : LockingCubeResult
    data object NoPotential : LockingCubeResult
    data object CubeCannotUseOnGrade : LockingCubeResult
    data object AllLinesLocked : LockingCubeResult
    data object UnsupportedItemType : LockingCubeResult
    data object NotEnoughCubes : LockingCubeResult
    data object NoAvailableOptions : LockingCubeResult

    data class Success(
        val beforePotential: RolledPotential,
        val afterPotential: RolledPotential,
        val lockedLineIndexes: Set<Int>,
        val consumeAmount: Int,
        val gradeUp: Boolean,
        val logSnapshot: CubeRollLogSnapshot,
    ) : LockingCubeResult
}

data class LockingLineToggleInput(
    val cube: CubeDefinition,
    val currentPotential: RolledPotential,
    val lockedLineIndexes: Set<Int>,
    val lineIndex: Int,
)

sealed interface LockingLineToggleResult {
    data object LineDoesNotExist : LockingLineToggleResult
    data object TooManyLockedLines : LockingLineToggleResult
    data object AllLinesLocked : LockingLineToggleResult

    data class Success(
        val lockedLineIndexes: Set<Int>,
    ) : LockingLineToggleResult
}
