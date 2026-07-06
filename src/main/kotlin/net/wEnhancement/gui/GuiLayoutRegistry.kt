package net.wEnhancement.gui

import org.bukkit.configuration.ConfigurationSection
import org.bukkit.configuration.file.YamlConfiguration
import org.bukkit.plugin.java.JavaPlugin
import java.io.File

data class RerollCubeLayout(
    val title: String,
    val size: Int,
    val equipmentSlot: Int,
    val rerollSlot: Int
)

data class  SelectionCubeLayout(
    val title: String,
    val selectionTitle: String,
    val size: Int,
    val equipmentSlot: Int,
    val rerollSlot: Int,
    val oldSlot: Int,
    val newSlot: Int,
    val keepOldSlot: Int,
    val applyNewSlot: Int,
)

data class LockingCubeLayout(
    val title: String,
    val size: Int,
    val equipmentSlot: Int,
    val rerollSlot: Int,
    val lockSlots: Map<Int, Int>
)

data class UnlockLayout(
    val title: String,
    val size: Int,
    val equipmentSlot: Int,
    val confirmSlot: Int
)

class GuiLayoutRegistry(
    private val plugin: JavaPlugin,
) {
    var rerollCube = RerollCubeLayout("&cRed Cube", 54, 22, 40)
        private set
    var selectionCube = SelectionCubeLayout("&8Black Cube", "&8Black Cube Selection", 54, 22, 40, 21, 23, 30, 32)
        private set
    var lockingCube = LockingCubeLayout("&fWhite Cube", 54, 22, 40, mapOf(15 to 0, 24 to 1, 33 to 2))
        private set
    var unlock = UnlockLayout("&ePotential Unlock", 54, 22, 40)
        private set

    fun reload() {
        val file = File(plugin.dataFolder, "gui.yml")
        if(!file.exists()) plugin.saveResource("gui.yml", false)

        val config = YamlConfiguration.loadConfiguration(file)
        rerollCube = readReroll(config.getConfigurationSection("layouts.reroll-cube"))
        selectionCube = readSelection(config.getConfigurationSection("layouts.selection-cube"))
        lockingCube = readLocking(config.getConfigurationSection("layouts.locking-cube"))
        unlock = readUnlock(config.getConfigurationSection("layouts .unlock"))
    }

    private fun readReroll(section: ConfigurationSection?) = RerollCubeLayout(
        title = section?.getString("title") ?: "&cRed Cube",
        size = section?.getInt("size", 54) ?: 54,
        equipmentSlot = section?.getInt("equipment-slot", 22) ?: 22,
        rerollSlot = section?.getInt("reroll-slot", 40) ?: 40,
    )

    private fun readSelection(section: ConfigurationSection?) = SelectionCubeLayout(
        title = section?.getString("title") ?: "&8Black Cube",
        selectionTitle = section?.getString("selection-title") ?: "&8Black Cube Selection",
        size = section?.getInt("size", 54) ?: 54,
        equipmentSlot = section?.getInt("equipment-slot", 22) ?: 22,
        rerollSlot = section?.getInt("reroll-slot", 40) ?: 40,
        oldSlot = section?.getInt("selection.old-slot", 21) ?: 21,
        newSlot = section?.getInt("selection.new-slot", 23) ?: 23,
        keepOldSlot = section?.getInt("selection.keep-old-slot", 30) ?: 30,
        applyNewSlot = section?.getInt("selection.apply-new-slot", 32) ?: 32,
    )

    private fun readLocking(section: ConfigurationSection?) = LockingCubeLayout(
        title = section?.getString("title") ?: "&fWhite Cube",
        size = section?.getInt("size", 54) ?: 54,
        equipmentSlot = section?.getInt("equipment-slot", 22) ?: 22,
        rerollSlot = section?.getInt("reroll-slot", 40) ?: 40,
        lockSlots = section?.getConfigurationSection("lock-slots")?.getKeys(false)
            ?.mapNotNull { key -> key.toIntOrNull()?.let { slot -> slot to section.getInt("lock-slots.$key") } }
            ?.toMap()
            ?: mapOf(15 to 0, 24 to 1, 33 to 2),
    )

    private fun readUnlock(section: ConfigurationSection?) = UnlockLayout(
        title = section?.getString("title") ?: "&ePotential Unlock",
        size = section?.getInt("size", 54) ?: 54,
        equipmentSlot = section?.getInt("equipment-slot", 22) ?: 22,
        confirmSlot = section?.getInt("confirm-slot", 40) ?: 40,
    )
}