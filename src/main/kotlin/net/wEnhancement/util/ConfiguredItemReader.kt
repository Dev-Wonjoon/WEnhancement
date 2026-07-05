package net.wEnhancement.util

import org.bukkit.configuration.ConfigurationSection

object ConfiguredItemReader {
    fun read(section: ConfigurationSection?): ConfiguredItem {
        if(section == null) {
            return ConfiguredItem(
                material = "stone",
                name = null,
                lore = emptyList(),
                customModelData = null,
                head = null
            )
        }

        val headSection = section.getConfigurationSection("head")
        val headType = HeadType.parse(headSection?.getString("type"))
        val headValue = headSection?.getString("value")

        val head = if(headType != null && !headValue.isNullOrBlank()) {
            HeadDefinition(
                type = headType,
                value = headValue
            )
        } else {
            null
        }

        return ConfiguredItem(
            material = section.getString("material", "stone") ?: "stone",
            name = section.getString("name"),
            lore = section.getStringList("lore"),
            customModelData = if (section.contains("custom-model-data")) {
              section.getInt("custom-model-data")
            } else {
                null
            },
            head = head
        )
    }
}