package net.wEnhancement.potential

data class PendingCubeSelection(
    val version: Int = 1,
    val cubeId: String,
    val cubeBehavior: String,
    val oldPotential: RolledPotential,
    val newPotential: RolledPotential,
    val createdAtMillis: Long = System.currentTimeMillis(),
)
