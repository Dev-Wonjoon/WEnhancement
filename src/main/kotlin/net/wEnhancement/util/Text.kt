package net.wEnhancement.util

import org.bukkit.ChatColor

object Text {
    fun color(value: String): String {
        return ChatColor.translateAlternateColorCodes('&', value)
    }

    fun color(values: List<String>): List<String> {
        return values.map { color(it) }
    }
}