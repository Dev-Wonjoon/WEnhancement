package net.wEnhancement.gui

import net.wEnhancement.WEnhancement
import net.wEnhancement.gui.cube.LockingGuiHandler
import net.wEnhancement.gui.cube.RerollGuiHandler
import net.wEnhancement.gui.cube.SelectionGuiHandler
import org.bukkit.entity.Player
import org.bukkit.event.EventHandler
import org.bukkit.event.Listener
import org.bukkit.event.inventory.InventoryClickEvent
import org.bukkit.event.inventory.InventoryCloseEvent
import org.bukkit.event.inventory.InventoryDragEvent

class CubeGuiListener(
    private val plugin: WEnhancement,
    private val rerollGuiListener: RerollGuiHandler,
    private val selectionGuiHandler: SelectionGuiHandler,
    private val lockingGuiHandler: LockingGuiHandler
) : Listener {
    private val rerollLayout
        get() = plugin.guiLayoutRegistry.rerollCube

    private val selectionLayout
        get() = plugin.guiLayoutRegistry.selectionCube

    private val lockingLayout
        get() = plugin.guiLayoutRegistry.lockingCube

    @EventHandler
    fun onInventoryClick(event: InventoryClickEvent) {
        val holder = event.inventory.holder as? CubeGuiHolder ?: return
        val rawSlot = event.rawSlot

        if (holder.animating) {
            event.isCancelled = true
            return
        }

        if (rawSlot < 0) {
            event.isCancelled = true
            return
        }

        if (rawSlot >= event.inventory.size) {
            event.isCancelled = event.isShiftClick
            return
        }

        when (holder.type) {
            CubeGuiType.REROLL -> rerollGuiListener.handleClick(event, holder, rawSlot)
            CubeGuiType.SELECTION -> selectionGuiHandler.handleClick(event, holder, rawSlot)
            CubeGuiType.LOCKING -> lockingGuiHandler.handleClick(event, holder, rawSlot)
        }
    }

    @EventHandler
    fun onInventoryDrag(event: InventoryDragEvent) {
        val holder = event.inventory.holder as? CubeGuiHolder ?: return
        if (holder.animating) {
            event.isCancelled = true
            return
        }

        val touchesTopInventory = event.rawSlots.any { slot ->
            slot >= 0 && slot < event.inventory.size
        }

        if (touchesTopInventory) {
            event.isCancelled = true
        }
    }

    @EventHandler
    fun onInventoryClose(event: InventoryCloseEvent) {
        val rerollLayout = rerollLayout
        val selectionLayout = selectionLayout
        val lockingLayout = lockingLayout
        val holder = event.inventory.holder as? CubeGuiHolder ?: return
        val player = event.player as? Player ?: return
        if (holder.animating) {
            plugin.guiAnimationService.restore(event.inventory, holder.animationOriginalItems)
            holder.animating = false
            holder.animationOriginalItems = emptyMap()
        }

        val equipmentSlot = when (holder.type) {
            CubeGuiType.REROLL -> rerollLayout.equipmentSlot
            CubeGuiType.SELECTION -> selectionLayout.equipmentSlot
            CubeGuiType.LOCKING -> lockingLayout.equipmentSlot
        }
        val item = if (holder.type == CubeGuiType.SELECTION && holder.pendingSelection != null) {
            holder.selectionEquipment
        } else {
            event.inventory.getItem(equipmentSlot)
        }

        if (holder.type == CubeGuiType.SELECTION && holder.pendingSelection != null && item != null && !item.type.isAir) {
            holder.selectionEquipment = null
            event.inventory.setItem(equipmentSlot, null)
            selectionGuiHandler.reopenSelectionResult(player, holder, item)
            return
        }

        InventoryReturn.giveOrStore(plugin, player, item)
        event.inventory.setItem(equipmentSlot, null)
    }
}
