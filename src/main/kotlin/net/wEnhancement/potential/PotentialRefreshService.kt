package net.wEnhancement.potential

import net.wEnhancement.WEnhancement
import org.bukkit.inventory.ItemStack
import org.bukkit.inventory.PlayerInventory

class PotentialRefreshService(
    private val plugin: WEnhancement
) {
    fun refreshOnlinePlayers(): Int {
        var refreshed = 0

        for (player in plugin.server.onlinePlayers) {
            refreshed += refreshInventory(player.inventory)

            val cursor = player.itemOnCursor
            if (refreshItem(cursor)) {
                player.setItemOnCursor(cursor)
                refreshed++
            }

            plugin.ecoStatApplier.refresh(player)
            player.updateInventory()
        }

        return refreshed
    }

    private fun refreshInventory(inventory: PlayerInventory): Int {
        var refreshed = 0

        val storage = inventory.storageContents
        refreshed += refreshContents(storage)
        inventory.storageContents = storage

        val armor = inventory.armorContents
        refreshed += refreshContents(armor)
        inventory.setArmorContents(armor)

        val extra = inventory.extraContents
        refreshed += refreshContents(extra)
        inventory.setExtraContents(extra)

        return refreshed
    }

    private fun refreshContents(items: Array<ItemStack?>): Int {
        var refreshed = 0

        for (index in items.indices) {
            if (refreshItem(items[index])) {
                refreshed++
            }
        }

        return refreshed
    }

    private fun refreshItem(item: ItemStack?): Boolean {
        if (item == null || item.type.isAir) {
            return false
        }

        val potential = plugin.potentialStore.readPotential(item) ?: return false
        plugin.potentialLoreRenderer.render(item, potential)
        return true
    }
}
