package net.wEnhancement.cube

import net.wEnhancement.logging.CubeRollLogSnapshot
import net.wEnhancement.options.ItemType
import net.wEnhancement.potential.RolledPotential

class RerollCubeController(
    private val rerollService: RerollCubeService,
) {
    fun reroll(command: RerollCubeCommand): RerollCubeResponse {
        return when (
            val result = rerollService.reroll(
                RerollCubeInput(
                    cube = command.cube,
                    currentPotential = command.currentPotential,
                    hasPendingSelection = command.hasPendingSelection,
                    itemType = command.itemType,
                    hasEnoughCubes = command.hasEnoughCubes,
                    equipmentMaterial = command.equipmentMaterial,
                )
            )
        ) {
            RerollCubeResult.PendingSelectionExists -> RerollCubeResponse.PendingSelectionExists
            RerollCubeResult.NoPotential -> RerollCubeResponse.NoPotential
            RerollCubeResult.CubeCannotUseOnGrade -> RerollCubeResponse.CubeCannotUseOnGrade
            RerollCubeResult.UnsupportedItemType -> RerollCubeResponse.UnsupportedItemType
            RerollCubeResult.NotEnoughCubes -> RerollCubeResponse.NotEnoughCubes
            RerollCubeResult.NoAvailableOptions -> RerollCubeResponse.NoAvailableOptions
            is RerollCubeResult.Success -> RerollCubeResponse.Success(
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
