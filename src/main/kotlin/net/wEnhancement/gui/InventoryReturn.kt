package net.wEnhancement.gui

import org.bukkit.entity.Player
import org.bukkit.inventory.ItemStack

object InventoryReturn {
    fun giveOrDrop(player: Player, item: ItemStack?) {
        if(item == null || item.type.isAir) return

        val leftovers = player.inventory.addItem(item)
        leftovers.values.forEach {
            player.world.dropItemNaturally(player.location, it)
        }
    }
}