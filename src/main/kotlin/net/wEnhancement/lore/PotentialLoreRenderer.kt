package net.wEnhancement.lore

import net.wEnhancement.options.OptionDefinition
import net.wEnhancement.options.OptionRegistry
import net.wEnhancement.potential.PotentialAttributeApplier
import net.wEnhancement.potential.PotentialGrade
import net.wEnhancement.potential.RolledPotential
import net.wEnhancement.util.Text
import org.bukkit.ChatColor
import org.bukkit.inventory.ItemStack
import org.bukkit.plugin.java.JavaPlugin
import java.util.regex.Pattern

class PotentialLoreRenderer(
    plugin: JavaPlugin,
    private val optionRegistry: OptionRegistry
) {
    companion object {
        private const val START_MARKER = "\u00A70\u00A71\u00A70\u00A72\u00A70\u00A73\u00A70\u00A74"
        private const val END_MARKER = "\u00A70\u00A75\u00A70\u00A76\u00A70\u00A77\u00A70\u00A78"
        private const val LEGACY_START_TOKEN = "WEnhancement:Potential:Start"
        private const val LEGACY_END_TOKEN = "WEnhancement:Potential:End"
    }

    private val attributeApplier = PotentialAttributeApplier(plugin, optionRegistry)

    fun render(
        item: ItemStack,
        potential: RolledPotential
    ): ItemStack {
        val meta = item.itemMeta ?: return item
        val originalLore = meta.lore ?: emptyList()

        val cleanedLore = removePotentialBlock(originalLore)
        val potentialLore = buildPotentialLore(potential)

        meta.lore = cleanedLore + potentialLore
        item.itemMeta = meta
        attributeApplier.apply(item, potential)

        return item
    }

    fun clear(item: ItemStack): ItemStack {
        val meta = item.itemMeta ?: return item
        val originalLore = meta.lore ?: emptyList()

        meta.lore = removePotentialBlock(originalLore)
        item.itemMeta = meta
        attributeApplier.clear(item)

        return item
    }

    private fun removePotentialBlock(lore: List<String>): List<String> {
        val result = mutableListOf<String>()
        var skipping = false

        for(line in lore) {
            if(isStartMarker(line)) {
                skipping = true
                continue
            }

            if(isEndMarker(line)) {
                skipping = false
                continue
            }

            if(!skipping && !isPotentialOptionLine(line)) {
                result += line
            }
        }

        return result
    }

    private fun isStartMarker(line: String): Boolean {
        return line == START_MARKER || line.contains(LEGACY_START_TOKEN)
    }

    private fun isEndMarker(line: String): Boolean {
        return line == END_MARKER || line.contains(LEGACY_END_TOKEN)
    }

    private fun isPotentialOptionLine(line: String): Boolean {
        val plainLine = ChatColor.stripColor(line)?.trim() ?: line.trim()
        return optionRegistry.all().any { option ->
            optionLineRegex(option).matches(plainLine)
        }
    }

    private fun optionLineRegex(option: OptionDefinition): Regex {
        val plainDisplay = ChatColor.stripColor(Text.color(option.display)) ?: option.display
        val escaped = Pattern.quote(plainDisplay)
            .replace("%value%", "\\E-?\\d+\\Q")
        return Regex("^$escaped$")
    }

    private fun buildPotentialLore(potential: RolledPotential): List<String> {
        val result = mutableListOf<String>()
        val gradeColor = colorForGrade(potential.grade)

        for(line in potential.lines) {
            val option = optionRegistry.get(line.optionId)
            if(option == null) {
                result += Text.color("&cUnknown option: ${line.optionId}")
                continue
            }

            result += Text.color(
                gradeColor + option.display.replace("%value%", line.value.toString())
            )
        }

        return result
    }

    private fun colorForGrade(grade: PotentialGrade): String {
        return when (grade) {
            PotentialGrade.RARE -> "&9"
            PotentialGrade.EPIC -> "&5"
            PotentialGrade.UNIQUE -> "&e"
            PotentialGrade.LEGENDARY -> "&6"
        }
    }
}