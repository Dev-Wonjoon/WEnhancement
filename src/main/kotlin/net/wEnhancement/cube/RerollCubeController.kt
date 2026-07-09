package net.wEnhancement.cube

import net.wEnhancement.logging.CubeRollLogSnapshot
import net.wEnhancement.options.ItemType
import net.wEnhancement.potential.RolledPotential

class RerollCubeController(
    private val rerollActionService: RerollCubeActionService,
) {
    fun reroll(command: RerollCubeCommand): RerollCubeResponse {
        return when (
            val result = rerollActionService.reroll(
                RerollCubeActionInput(
                    cube = command.cube,
                    currentPotential = command.currentPotential,
                    hasPendingSelection = command.hasPendingSelection,
                    itemType = command.itemType,
                    hasEnoughCubes = command.hasEnoughCubes,
                    equipmentMaterial = command.equipmentMaterial,
                )
            )
        ) {
            RerollCubeActionResult.PendingSelectionExists -> RerollCubeResponse.PendingSelectionExists
            RerollCubeActionResult.NoPotential -> RerollCubeResponse.NoPotential
            RerollCubeActionResult.CubeCannotUseOnGrade -> RerollCubeResponse.CubeCannotUseOnGrade
            RerollCubeActionResult.UnsupportedItemType -> RerollCubeResponse.UnsupportedItemType
            RerollCubeActionResult.NotEnoughCubes -> RerollCubeResponse.NotEnoughCubes
            RerollCubeActionResult.NoAvailableOptions -> RerollCubeResponse.NoAvailableOptions
            is RerollCubeActionResult.Success -> RerollCubeResponse.Success(
                afterPotential = result.afterPotential,
                consumeAmount = result.consumeAmount,
                gradeUp = result.gradeUp,
                logSnapshot = result.logSnapshot,
            )
        }
    }
}

data class RerollCubeCommand(
    val cube: CubeDefinition,
    val currentPotential: RolledPotential?,
    val hasPendingSelection: Boolean,
    val itemType: ItemType?,
    val hasEnoughCubes: Boolean,
    val equipmentMaterial: String,
)

sealed interface RerollCubeResponse {
    data object PendingSelectionExists : RerollCubeResponse
    data object NoPotential : RerollCubeResponse
    data object CubeCannotUseOnGrade : RerollCubeResponse
    data object UnsupportedItemType : RerollCubeResponse
    data object NotEnoughCubes : RerollCubeResponse
    data object NoAvailableOptions : RerollCubeResponse

    data class Success(
        val afterPotential: RolledPotential,
        val consumeAmount: Int,
        val gradeUp: Boolean,
        val logSnapshot: CubeRollLogSnapshot,
    ) : RerollCubeResponse
}