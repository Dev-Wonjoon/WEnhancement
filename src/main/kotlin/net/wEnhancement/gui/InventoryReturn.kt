package net.wEnhancement.gui

import net.wEnhancement.WEnhancement
import org.bukkit.entity.Player
import org.bukkit.inventory.ItemStack

object InventoryReturn {
    fun giveOrStore(plugin: WEnhancement, player: Player, item: ItemStack?) {
        plugin.itemRecoveryService.giveOrStore(player, item)
    }
}
