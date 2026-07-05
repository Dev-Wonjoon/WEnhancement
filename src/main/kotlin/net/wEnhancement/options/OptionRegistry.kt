package net.wEnhancement.options

import net.wEnhancement.potential.PotentialGrade
import org.bukkit.configuration.file.YamlConfiguration
import org.bukkit.plugin.java.JavaPlugin
import java.io.File

class OptionRegistry(
    private val plugin: JavaPlugin
) {
    private val options = mutableMapOf<String, OptionDefinition>()

    fun reload() {
        options.clear()

        val file = File(plugin.dataFolder, "options.yml")
        if(!file.exists()) {
            plugin.saveResource("options.yml", false)
        }

        loadOptions(File(plugin.dataFolder, generatedFileName()))
        loadOptions(file)

        plugin.logger.info("Loaded ${options.size} potential options.")
    }

    private fun loadOptions(file: File) {
        if (!file.exists()) {
            return
        }

        val config = YamlConfiguration.loadConfiguration(file)
        val root = config.getConfigurationSection("options") ?: return

        for(optionId in root.getKeys(false)) {
            val section = root.getConfigurationSection(optionId) ?: continue

            val category = section.getString("category", "combat") ?: "combat"
            val display = section.getString("display") ?: optionId
            val stat = section.getString("stat") ?: optionId
            val operation = OptionOperation.parse(section.getString("operation"))
            val requireStatExists = section.getBoolean("require-stat-exists", true)

            val itemTypes = section.getStringList("item-types")
                .mapNotNull { ItemType.parse(it) }
                .toSet()

            val gradesSection = section.getConfigurationSection("grades") ?: continue
            val grades = mutableMapOf<PotentialGrade, GradeOptionRange>()

            for(gradeKey in gradesSection.getKeys(false)) {
                val grade = PotentialGrade.parse(gradeKey) ?: continue
                val gradeSection = gradesSection.getConfigurationSection(gradeKey) ?: continue

                grades[grade] = GradeOptionRange(
                    min = gradeSection.getInt("min"),
                    max = gradeSection.getInt("max"),
                    weight = gradeSection.getInt("weight", 100),
                )
            }

            options[optionId] = OptionDefinition(
                id = optionId,
                category = category,
                display = display,
                stat = stat,
                operation = operation,
                itemTypes = itemTypes,
                requireStatExists = requireStatExists,
                grades = grades,
            )
        }
    }

    private fun generatedFileName(): String {
        return plugin.config.getString("eco-sync.generated-options-file", "options.generated.yml")
            ?: "options.generated.yml"
    }

    fun get(id: String): OptionDefinition? {
        return options[id]
    }

    fun all(): Collection<OptionDefinition> {
        return options.values
    }

    fun findRollable(
        grade: PotentialGrade,
        itemType: ItemType,
    ): List<OptionDefinition> {
        return options.values.filter { option ->
            option.itemTypes.contains(itemType) && option.grades.containsKey(grade)
        }
    }
}
