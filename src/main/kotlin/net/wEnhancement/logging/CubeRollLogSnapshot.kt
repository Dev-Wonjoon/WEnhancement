package net.wEnhancement.logging

import net.wEnhancement.potential.RolledPotential
import java.util.UUID

data class CubeRollLogSnapshot(
    val eventType: CubeRollLogEventType,
    val cubeId: String? = null,
    val cubeBehavior: String? = null,
    val unlockId: String? = null,
    val itemType: String? = null,
    val equipmentMaterial: String? = null,
    val beforePotential: RolledPotential? = null,
    val candidatePotential: RolledPotential? = null,
    val afterPotential: RolledPotential? = null,
    val consumeAmount: Int = 0,
    val lockedLines: Int = 0,
) {
    fun toEvent(
        playerUuid: UUID,
        playerName: String,
    ): CubeRollLogEvent {
        return CubeRollLogEvent(
            playerUuid = playerUuid,
            playerName = playerName,
            eventType = eventType,
            cubeId = cubeId,
            cubeBehavior = cubeBehavior,
            unlockId = unlockId,
            itemType = itemType,
            equipmentMaterial = equipmentMaterial,
            beforePotential = beforePotential,
            candidatePotential = candidatePotential,
            afterPotential = afterPotential,
            consumeAmount = consumeAmount,
            lockedLines = lockedLines,
        )
    }
}