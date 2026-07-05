package net.wEnhancement.unlock

import net.wEnhancement.potential.PotentialGrade
import net.wEnhancement.util.ConfiguredItem

data class UnlockDefinition(
    val id: String,
    val display: String,
    val item: ConfiguredItem,
    val initialGrade: PotentialGrade,
    val lineCount: Int
)
