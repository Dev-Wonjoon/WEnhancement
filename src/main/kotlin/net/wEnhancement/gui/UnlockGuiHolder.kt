package net.wEnhancement.gui

import net.wEnhancement.unlock.UnlockDefinition
import org.bukkit.inventory.EquipmentSlot
import org.bukkit.inventory.Inventory
import org.bukkit.inventory.InventoryHolder

class UnlockGuiHolder(
    val unlock: UnlockDefinition,
    val hand: EquipmentSlot
) : InventoryHolder {

    private var inventory: Inventory? = null

    fun bind(inventory: Inventory) {
        this.inventory = inventory
    }

    override fun getInventory(): Inventory {
        return inventory ?: error("Inventory is not bound yet.")
    }
}