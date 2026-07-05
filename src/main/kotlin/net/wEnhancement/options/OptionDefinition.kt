package net.wEnhancement.options

import net.wEnhancement.potential.PotentialGrade

data class GradeOptionRange(
    val min: Int,
    val max: Int,
    val weight: Int
)

data class OptionDefinition(
    val id: String,
    val category: String,
    val display: String,
    val stat: String,
    val operation: OptionOperation,
    val itemTypes: Set<ItemType>,
    val requireStatExists: Boolean,
    val grades: Map<PotentialGrade, GradeOptionRange>
)
