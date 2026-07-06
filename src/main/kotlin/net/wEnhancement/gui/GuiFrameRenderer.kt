package net.wEnhancement.gui

import net.wEnhancement.util.Text
import org.bukkit.Bukkit
import org.bukkit.Material
import org.bukkit.inventory.Inventory
import org.bukkit.inventory.InventoryHolder
import org.bukkit.inventory.ItemStack

object GuiFrameRenderer {
    private val cornerSlots = setOf(0, 8, 45, 53)

    fun create(holder: InventoryHolder, size: Int, title: String): Inventory {
        return Bukkit.createInventory(holder, size, Text.color(title))
    }

    fun fillDefaultBackground(inventory: Inventory, skippedSlots: Set<Int>) {
        for(slot in 0 until inventory.size) {
            if(slot in skippedSlots) continue
            inventory.setItem(
                slot,
                if(slot in cornerSlots) named(Material.WHITE_STAINED_GLASS_PANE, " ")
                else named(Material.GRAY_STAINED_GLASS_PANE, " ")
            )
        }
    }

    fun named(material: Material, name: String): ItemStack {
        val item = ItemStack(material)
        val meta = item.itemMeta ?: return item
        meta.setDisplayName(Text.color(name))
        item.itemMeta = meta
        return item
    }
}