package net.wEnhancement.logging

import net.wEnhancement.potential.RolledPotential
import java.time.Instant
import java.util.UUID

data class CubeRollLogEvent(
    val eventId: UUID = UUID.randomUUID(),
    val createdAt: Instant = Instant.now(),
    val playerUuid: UUID,
    val playerName: String,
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
    val serverName: String? = null
)
