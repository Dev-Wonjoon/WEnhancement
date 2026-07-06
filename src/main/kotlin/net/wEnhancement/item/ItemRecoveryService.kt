package net.wEnhancement.item

import org.bukkit.configuration.file.YamlConfiguration
import org.bukkit.entity.Player
import org.bukkit.inventory.ItemStack
import org.bukkit.plugin.java.JavaPlugin
import java.io.File
import java.util.UUID

class ItemRecoveryService(
    private val plugin: JavaPlugin
) {
    private val file = File(plugin.dataFolder, "recovery.yml")

    fun giveOrStore(player: Player, item: ItemStack?) {
        if (item == null || item.type.isAir) {
            return
        }

        if (!player.isOnline) {
            store(player.uniqueId, item)
            return
        }

        val leftovers = player.inventory.addItem(item.clone())
        if (leftovers.isNotEmpty()) {
            leftovers.values.forEach { leftover -> store(player.uniqueId, leftover) }
            player.sendMessage("Inventory is full. Returned item(s) were stored for recovery.")
        }
    }

    fun store(playerId: UUID, item: ItemStack?) {
        if (item == null || item.type.isAir) {
            return
        }

        val config = load()
        val path = pathFor(playerId)
        val items = readItems(config, path).toMutableList()
        items += item.clone()

        config.set(path, items)
        config.save(file)
    }

    fun restore(player: Player): Int {
        val config = load()
        val path = pathFor(player.uniqueId)
        val items = readItems(config, path)
        if (items.isEmpty()) {
            return 0
        }

        val remaining = mutableListOf<ItemStack>()
        var restored = 0

        for (item in items) {
            val leftovers = player.inventory.addItem(item.clone())
            if (leftovers.isEmpty()) {
                restored++
            } else {
                remaining += leftovers.values.map(ItemStack::clone)
            }
        }

        if (remaining.isEmpty()) {
            config.set(path, null)
        } else {
            config.set(path, remaining)
            player.sendMessage("Inventory is full. Some recovered item(s) are still stored.")
        }

        config.save(file)
        return restored
    }

    private fun load(): YamlConfiguration {
        if (!file.parentFile.exists()) {
            file.parentFile.mkdirs()
        }

        return YamlConfiguration.loadConfiguration(file)
    }

    private fun readItems(config: YamlConfiguration, path: String): List<ItemStack> {
        return config.getList(path)
            ?.filterIsInstance<ItemStack>()
            ?: emptyList()
    }

    private fun pathFor(playerId: UUID): String {
        return "players.$playerId.items"
    }
}
