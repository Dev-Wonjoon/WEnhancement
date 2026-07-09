package net.wEnhancement.gui

import org.bukkit.event.inventory.InventoryClickEvent

interface CubeGuiHandler {
    fun handleClick(
        event: InventoryClickEvent,
        holder: CubeGuiHolder,
        rawSlot: Int
    )
}