package net.wEnhancement.cube

import net.wEnhancement.logging.CubeRollLogEventType
import net.wEnhancement.logging.CubeRollLogSnapshot
import net.wEnhancement.options.ItemType
import net.wEnhancement.potential.PendingCubeSelection
import net.wEnhancement.potential.RolledPotential

class SelectionCubeController(
    private val selectionService: SelectionCubeService,
) {
    fun generateCandidate(command: SelectionCubeCandidateCommand): SelectionCubeCandidateResponse {
        return when (
            val result = selectionService.generateCandidate(
                SelectionCubeCandidateInput(
                    cube = command.cube,
                    basePotential = command.basePotential,
                    itemType = command.itemType,
                    hasEnoughCubes = command.hasEnoughCubes,
                    logEventType = command.logEventType,
                    equipmentMaterial = command.equipmentMaterial,
                )
            )
        ) {
            SelectionCubeCandidateResult.NoPotential -> SelectionCubeCandidateResponse.NoPotential
            SelectionCubeCandidateResult.CubeCannotUseOnGrade -> SelectionCubeCandidateResponse.CubeCannotUseOnGrade
            SelectionCubeCandidateResult.UnsupportedItemType -> SelectionCubeCandidateResponse.UnsupportedItemType
            SelectionCubeCandidateResult.NotEnoughCubes -> SelectionCubeCandidateResponse.NotEnoughCubes
            SelectionCubeCandidateResult.NoAvailableOptions -> SelectionCubeCandidateResponse.NoAvailableOptions
            is SelectionCubeCandidateResult.Success -> SelectionCubeCandidateResponse.Success(
                pending = result.pending,
                itemType = result.itemType,
                consumeAmount = result.consumeAmount,
                gradeUp = result.gradeUp,
                logSnapshot = result.logSnapshot,
            )
        }
    }

    fun select(command: SelectionCubeSelectCommand): SelectionCubeSelectResponse {
        return when (
            val result = selectionService.select(
                SelectionCubeSelectInput(
                    cube = command.cube,
                    pending = command.pending,
                    choice = command.choice,
                    itemType = command.itemType,
                    equipmentMaterial = command.equipmentMaterial,
                )
            )
        ) {
            is SelectionCubeSelectResult.Success -> SelectionCubeSelectResponse.Success(
                selectedPotential = result.selectedPotential,
                logSnapshot = result.logSnapshot,
            )
        }
    }
}

data class SelectionCubeCandidateCommand(
    val cube: CubeDefinition,
    val basePotential: RolledPotential?,
    val itemType: ItemType?,
    val hasEnoughCubes: Boolean,
    val logEventType: CubeRollLogEventType,
    val equipmentMaterial: String,
)

sealed interface SelectionCubeCandidateResponse {
    data object NoPotential : SelectionCubeCandidateResponse
    data object CubeCannotUseOnGrade : SelectionCubeCandidateResponse
    data object UnsupportedItemType : SelectionCubeCandidateResponse
    data object NotEnoughCubes : SelectionCubeCandidateResponse
    data object NoAvailableOptions : SelectionCubeCandidateResponse

    data class Success(
        val pending: PendingCubeSelection,
        val itemType: ItemType,
        val consumeAmount: Int,
        val gradeUp: Boolean,
        val logSnapshot: CubeRollLogSnapshot,
    ) : SelectionCubeCandidateResponse
}

data class SelectionCubeSelectCommand(
    val cube: CubeDefinition,
    val pending: PendingCubeSelection,
    val choice: SelectionCubeChoice,
    val itemType: ItemType?,
    val equipmentMaterial: String,
)

sealed interface SelectionCubeSelectResponse {
    data class Success(
        val selectedPotential: RolledPotential,
        val logSnapshot: CubeRollLogSnapshot,
    ) : SelectionCubeSelectResponse
}
