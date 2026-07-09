package net.wEnhancement.cube

import net.wEnhancement.logging.CubeRollLogSnapshot
import net.wEnhancement.options.ItemType
import net.wEnhancement.potential.RolledPotential

class LockingCubeController(
    private val lockingCubeService: LockingCubeService,
) {
    fun reroll(command: LockingCubeCommand): LockingCubeResponse {
        return when (
            val result = lockingCubeService.reroll(
                LockingCubeInput(
                    cube = command.cube,
                    currentPotential = command.currentPotential,
                    hasPendingSelection = command.hasPendingSelection,
                    itemType = command.itemType,
                    lockedLineIndexes = command.lockedLineIndexes,
                    hasEnoughCubes = command.hasEnoughCubes,
                    equipmentMaterial = command.equipmentMaterial,
                )
            )
        ) {
            LockingCubeResult.PendingSelectionExists -> LockingCubeResponse.PendingSelectionExists
            LockingCubeResult.NoPotential -> LockingCubeResponse.NoPotential
            LockingCubeResult.CubeCannotUseOnGrade -> LockingCubeResponse.CubeCannotUseOnGrade
            LockingCubeResult.AllLinesLocked -> LockingCubeResponse.AllLinesLocked
            LockingCubeResult.UnsupportedItemType -> LockingCubeResponse.UnsupportedItemType
            LockingCubeResult.NotEnoughCubes -> LockingCubeResponse.NotEnoughCubes
            LockingCubeResult.NoAvailableOptions -> LockingCubeResponse.NoAvailableOptions
            is LockingCubeResult.Success -> LockingCubeResponse.Success(
                afterPotential = result.afterPotential,
                lockedLineIndexes = result.lockedLineIndexes,
                consumeAmount = result.consumeAmount,
                gradeUp = result.gradeUp,
                logSnapshot = result.logSnapshot,
            )
        }
    }

    fun toggleLockedLine(command: LockingLineToggleCommand): LockingLineToggleResponse {
        return when (
            val result = lockingCubeService.toggleLockedLine(
                LockingLineToggleInput(
                    cube = command.cube,
                    currentPotential = command.currentPotential,
                    lockedLineIndexes = command.lockedLineIndexes,
                    lineIndex = command.lineIndex,
                )
            )
        ) {
            LockingLineToggleResult.LineDoesNotExist -> LockingLineToggleResponse.LineDoesNotExist
            LockingLineToggleResult.TooManyLockedLines -> LockingLineToggleResponse.TooManyLockedLines
            LockingLineToggleResult.AllLinesLocked -> LockingLineToggleResponse.AllLinesLocked
            is LockingLineToggleResult.Success -> LockingLineToggleResponse.Success(result.lockedLineIndexes)
        }
    }
}

data class LockingCubeCommand(
    val cube: CubeDefinition,
    val currentPotential: RolledPotential?,
    val hasPendingSelection: Boolean,
    val itemType: ItemType?,
    val lockedLineIndexes: Set<Int>,
    val hasEnoughCubes: Boolean,
    val equipmentMaterial: String,
)

sealed interface LockingCubeResponse {
    data object PendingSelectionExists : LockingCubeResponse
    data object NoPotential : LockingCubeResponse
    data object CubeCannotUseOnGrade : LockingCubeResponse
    data object AllLinesLocked : LockingCubeResponse
    data object UnsupportedItemType : LockingCubeResponse
    data object NotEnoughCubes : LockingCubeResponse
    data object NoAvailableOptions : LockingCubeResponse

    data class Success(
        val afterPotential: RolledPotential,
        val lockedLineIndexes: Set<Int>,
        val consumeAmount: Int,
        val gradeUp: Boolean,
        val logSnapshot: CubeRollLogSnapshot,
    ) : LockingCubeResponse
}

data class LockingLineToggleCommand(
    val cube: CubeDefinition,
    val currentPotential: RolledPotential,
    val lockedLineIndexes: Set<Int>,
    val lineIndex: Int,
)

sealed interface LockingLineToggleResponse {
    data object LineDoesNotExist : LockingLineToggleResponse
    data object TooManyLockedLines : LockingLineToggleResponse
    data object AllLinesLocked : LockingLineToggleResponse

    data class Success(
        val lockedLineIndexes: Set<Int>,
    ) : LockingLineToggleResponse
}
