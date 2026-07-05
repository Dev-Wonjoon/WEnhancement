package net.wEnhancement.potential

import net.wEnhancement.options.ItemType
import net.wEnhancement.options.OptionDefinition
import net.wEnhancement.options.OptionRegistry
import kotlin.random.Random

class PotentialRoller(
    private val optionRegistry: OptionRegistry,
    private val random: Random = Random.Default,
) {
    fun roll(
        grade: PotentialGrade,
        itemType: ItemType,
        lineCount: Int,
        allowDuplicateOptions: Boolean
    ): RolledPotential? {
        val lines = mutableListOf<PotentialLine>()
        val usedOptionIds = mutableSetOf<String>()

        repeat(lineCount) {
            val candidates = optionRegistry.findRollable(grade, itemType)
                .filter { option ->
                    allowDuplicateOptions || !usedOptionIds.contains(option.id)
                }

            if(candidates.isEmpty()) {
                return null
            }

            val option = pickWeighted(candidates, grade) ?: return null
            val range = option.grades[grade] ?: return null

            val value = random.nextInt(range.min, range.max + 1)

            lines += PotentialLine(
                option.id,
                value = value
            )

            usedOptionIds += option.id
        }

        if(lines.isEmpty()) return null

        return RolledPotential(
            version = 1,
            grade = grade,
            lines = lines
        )
    }

    fun rerollUnlockedLines(
        current: RolledPotential,
        itemType: ItemType,
        lockedLineIndexes: Set<Int>,
        allowDuplicateOptions: Boolean
    ): RolledPotential? {
        val newLines = current.lines.toMutableList()
        val usedOptionIds = mutableSetOf<String>()

        if(!allowDuplicateOptions) {
            current.lines.forEachIndexed { index, line ->
                if(index in lockedLineIndexes) {
                    usedOptionIds += line.optionId
                }
            }
        }

        for(index in current.lines.indices) {
            if(index in lockedLineIndexes) { continue }

            val candidates = optionRegistry.findRollable(current.grade, itemType)
                .filter { option ->
                    allowDuplicateOptions || !usedOptionIds.contains(option.id)
                }

            if(candidates.isEmpty()) {
                return null
            }

            val option = pickWeighted(candidates, current.grade) ?: return null
            val range = option.grades[current.grade] ?: return null
            val value = random.nextInt(range.min, range.max + 1)

            newLines[index] = PotentialLine(
                optionId = option.id,
                value = value
            )

            usedOptionIds += option.id
        }

        return current.copy(
            version = 1,
            lines = newLines
        )
    }

    private fun pickWeighted(
        options: List<OptionDefinition>,
        grade: PotentialGrade
    ): OptionDefinition? {
        val totalWeight = options.sumOf { option ->
            option.grades[grade]?.weight ?: 0
        }

        if (totalWeight <= 0) return null

        var cursor = random.nextInt(totalWeight)

        for (option in options) {
            val weight = option.grades[grade]?.weight ?: 0

            if (cursor < weight) {
                return option
            }

            cursor -= weight
        }

        return options.lastOrNull()
    }
}