package net.wEnhancement.potential

data class RolledPotential(
    val version: Int = 1,
    val grade: PotentialGrade,
    val lines: List<PotentialLine>
)