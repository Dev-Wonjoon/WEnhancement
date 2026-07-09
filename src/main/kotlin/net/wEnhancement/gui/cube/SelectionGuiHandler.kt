package net.wEnhancement.gui.cube

import net.wEnhancement.cube.SelectionCubeController
import net.wEnhancement.gui.CubeGuiHandler
import net.wEnhancement.gui.CubeGuiHolder
import org.bukkit.entity.Player
import org.bukkit.event.inventory.InventoryClickEvent
import org.bukkit.inventory.ItemStack

class SelectionGuiHandler(
    private val controller: SelectionCubeController
) : CubeGuiHandler {
    override fun handleClick(
        event: InventoryClickEvent,
        holder: CubeGuiHolder,
        rawSlot: Int
    ) {
        controller.handleClick(event, holder, rawSlot)
    }

    fun reopenSelectionResult(
        player: Player,
        holder: CubeGuiHolder,
        equipmentSlot: ItemStack
    ) {
        controller.reopenSelectionResult(player, holder, equipmentSlot)
    }
}