package net.wEnhancement.gui

import net.wEnhancement.item.ItemBuilder
import net.wEnhancement.util.ConfiguredItem
import net.wEnhancement.util.ConfiguredItemReader
import org.bukkit.configuration.file.YamlConfiguration
import org.bukkit.inventory.ItemStack
import org.bukkit.plugin.java.JavaPlugin
import java.io.File

class GuiItemRegistry(
    private val plugin: JavaPlugin
) {
    private val itemBuilder = ItemBuilder()
    private var rerollButton = itemBuilder.build(
        ConfiguredItem(
            material = "player_head",
            name = "&eReroll",
            lore = emptyList(),
            customModelData = null,
            head = null
        )
    )

    fun reload() {
        val file = File(plugin.dataFolder, "gui.yml")
        if (!file.exists()) {
            plugin.saveResource("gui.yml", false)
        }

        val config = YamlConfiguration.loadConfiguration(file)
        rerollButton = itemBuilder.build(
            ConfiguredItemReader.read(config.getConfigurationSection("buttons.reroll"))
        )
    }

    fun rerollButton(): ItemStack {
        return rerollButton.clone()
    }
}
