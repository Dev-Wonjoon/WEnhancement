package net.wEnhancement.gui

import net.wEnhancement.cube.CubeDefinition
import net.wEnhancement.potential.PendingCubeSelection
import org.bukkit.inventory.EquipmentSlot
import org.bukkit.inventory.Inventory
import org.bukkit.inventory.InventoryHolder
import org.bukkit.inventory.ItemStack

class CubeGuiHolder(
    val type: CubeGuiType,
    val cube: CubeDefinition,
    val hand: EquipmentSlot,
    val pendingSelection: PendingCubeSelection? = null,
    var lockedLineIndexes: Set<Int> = emptySet(),
    var blackSelectionEquipment: ItemStack? = null,
    var animating: Boolean = false,
    var animationOriginalItems: Map<Int, ItemStack?> = emptyMap()
) : InventoryHolder {

    private var inventory: Inventory? = null

    fun bind(inventory: Inventory) {
        this.inventory = inventory
    }

    override fun getInventory(): Inventory {
        return inventory ?: error("Inventory is not bound yet.")
    }
}
