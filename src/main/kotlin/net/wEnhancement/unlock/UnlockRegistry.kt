package net.wEnhancement.unlock

import net.wEnhancement.potential.PotentialGrade
import net.wEnhancement.util.ConfiguredItemReader
import org.bukkit.configuration.file.YamlConfiguration
import org.bukkit.plugin.java.JavaPlugin
import java.io.File

class UnlockRegistry(
    private val plugin: JavaPlugin
) {
    private val unlocks = mutableMapOf<String, UnlockDefinition>()

    fun reload() {
        unlocks.clear()

        val file = File(plugin.dataFolder, "unlocks.yml")
        if(!file.exists()) {
            plugin.saveResource("unlocks.yml", false)
        }

        val config = YamlConfiguration.loadConfiguration(file)
        val root = config.getConfigurationSection("unlocks") ?: return

        for(unlockId in root.getKeys(false)) {
            val section = root.getConfigurationSection(unlockId) ?: continue
            val grade = PotentialGrade.parse(section.getString("initial-grade")) ?: PotentialGrade.RARE

            unlocks[unlockId] = UnlockDefinition(
                id = unlockId,
                display = section.getString("display", unlockId) ?: unlockId,
                item = ConfiguredItemReader.read(section.getConfigurationSection("item")),
                initialGrade = grade,
                lineCount = section.getInt("line-count", 3)
            )
        }

        plugin.logger.info("Loaded ${unlocks.size} unlock items.")
    }

    fun get(id: String): UnlockDefinition? = unlocks[id]

    fun all(): Collection<UnlockDefinition> = unlocks.values
}