package net.wEnhancement.gui

import net.wEnhancement.item.ItemBuilder
import net.wEnhancement.util.ConfiguredItem
import net.wEnhancement.util.ConfiguredItemReader
import org.bukkit.configuration.ConfigurationSection
import org.bukkit.configuration.file.YamlConfiguration
import org.bukkit.inventory.ItemStack
import org.bukkit.plugin.java.JavaPlugin
import java.io.File

data class GuiAnimationFrame(
    val ticks: Long,
    val slots: List<Int>,
    val item: ItemStack
)

data class GuiAnimation(
    val enabled: Boolean,
    val frames: List<GuiAnimationFrame>
)

class GuiAnimationRegistry(
    private val plugin: JavaPlugin
) {
    private val itemBuilder = ItemBuilder()
    private var rerollCooldownTicks: Long = DEFAULT_COOLDOWN_TICKS
    private var rerollAnimation: GuiAnimation = defaultRerollAnimation()
    private var gradeUpAnimation: GuiAnimation = defaultGradeUpAnimation()

    fun reload() {
        val file = File(plugin.dataFolder, "gui.yml")
        if (!file.exists()) {
            plugin.saveResource("gui.yml", false)
        }

        val config = YamlConfiguration.loadConfiguration(file)
        ensureDefaults(config, file)

        rerollCooldownTicks = config.getLong("reroll-cooldown-ticks", DEFAULT_COOLDOWN_TICKS)
            .coerceAtLeast(0)
        rerollAnimation = readAnimation(config.getConfigurationSection("animations.reroll"))
            ?: defaultRerollAnimation()
        gradeUpAnimation = readAnimation(config.getConfigurationSection("animations.grade-up"))
            ?: defaultGradeUpAnimation()
    }

    fun cooldownTicks(): Long {
        return rerollCooldownTicks
    }

    fun animation(gradeUp: Boolean): GuiAnimation {
        return if (gradeUp) gradeUpAnimation else rerollAnimation
    }

    private fun readAnimation(section: ConfigurationSection?): GuiAnimation? {
        if (section == null) {
            return null
        }

        val framesSection = section.getConfigurationSection("frames") ?: return null
        val frames = framesSection.getKeys(false)
            .sortedWith(compareBy({ it.toIntOrNull() ?: Int.MAX_VALUE }, { it }))
            .mapNotNull { key ->
                val frameSection = framesSection.getConfigurationSection(key) ?: return@mapNotNull null
                val slots = frameSection.getIntegerList("slots")
                if (slots.isEmpty()) {
                    return@mapNotNull null
                }

                GuiAnimationFrame(
                    ticks = frameSection.getLong("ticks", 2L).coerceAtLeast(1L),
                    slots = slots,
                    item = itemBuilder.build(
                        ConfiguredItemReader.read(frameSection.getConfigurationSection("item"))
                    )
                )
            }

        return GuiAnimation(
            enabled = section.getBoolean("enabled", true),
            frames = frames
        )
    }

    private fun ensureDefaults(config: YamlConfiguration, file: File) {
        var changed = false

        if (!config.contains("reroll-cooldown-ticks")) {
            config.set("reroll-cooldown-ticks", DEFAULT_COOLDOWN_TICKS)
            changed = true
        }

        if (!config.contains("animations.reroll")) {
            writeDefaultAnimation(config, "animations.reroll", defaultRerollFrameConfigs())
            changed = true
        }

        if (!config.contains("animations.grade-up")) {
            writeDefaultAnimation(config, "animations.grade-up", defaultGradeUpFrameConfigs())
            changed = true
        }

        if (changed) {
            config.save(file)
        }
    }

    private fun writeDefaultAnimation(
        config: YamlConfiguration,
        path: String,
        frames: List<DefaultFrameConfig>
    ) {
        config.set("$path.enabled", true)

        frames.forEachIndexed { index, frame ->
            val framePath = "$path.frames.${index + 1}"
            config.set("$framePath.ticks", frame.ticks)
            config.set("$framePath.slots", frame.slots)
            config.set("$framePath.item.material", frame.item.material)
            config.set("$framePath.item.name", frame.item.name)
            config.set("$framePath.item.lore", frame.item.lore)
            config.set("$framePath.item.custom-model-data", frame.item.customModelData)
        }
    }

    private fun defaultRerollAnimation(): GuiAnimation {
        return GuiAnimation(
            enabled = true,
            frames = defaultRerollFrameConfigs().map { it.toFrame(itemBuilder) }
        )
    }

    private fun defaultGradeUpAnimation(): GuiAnimation {
        return GuiAnimation(
            enabled = true,
            frames = defaultGradeUpFrameConfigs().map { it.toFrame(itemBuilder) }
        )
    }

    private data class DefaultFrameConfig(
        val ticks: Long,
        val slots: List<Int>,
        val item: ConfiguredItem
    ) {
        fun toFrame(itemBuilder: ItemBuilder): GuiAnimationFrame {
            return GuiAnimationFrame(
                ticks = ticks,
                slots = slots,
                item = itemBuilder.build(item)
            )
        }
    }

    private companion object {
        private const val DEFAULT_COOLDOWN_TICKS = 10L

        private fun defaultRerollFrameConfigs(): List<DefaultFrameConfig> {
            return listOf(
                defaultFrame(2, listOf(20, 22, 24), "LIGHT_BLUE_STAINED_GLASS_PANE", "&bRolling..."),
                defaultFrame(2, listOf(19, 21, 23, 25), "CYAN_STAINED_GLASS_PANE", "&bRolling..."),
                defaultFrame(2, listOf(20, 22, 24), "BLUE_STAINED_GLASS_PANE", "&9Rolling...")
            )
        }

        private fun defaultGradeUpFrameConfigs(): List<DefaultFrameConfig> {
            return listOf(
                defaultFrame(2, listOf(13, 21, 22, 23, 31), "YELLOW_STAINED_GLASS_PANE", "&eGrade Up!"),
                defaultFrame(2, listOf(4, 12, 14, 20, 24, 30, 32, 40), "ORANGE_STAINED_GLASS_PANE", "&6Grade Up!"),
                defaultFrame(4, listOf(13, 21, 22, 23, 31), "GOLD_BLOCK", "&6Grade Up!")
            )
        }

        private fun defaultFrame(
            ticks: Long,
            slots: List<Int>,
            material: String,
            name: String
        ): DefaultFrameConfig {
            return DefaultFrameConfig(
                ticks = ticks,
                slots = slots,
                item = ConfiguredItem(
                    material = material,
                    name = name,
                    lore = emptyList(),
                    customModelData = null,
                    head = null
                )
            )
        }
    }
}
