package net.wEnhancement.gui.cube

import net.wEnhancement.cube.CubeDefinition
import net.wEnhancement.gui.CubeGuiHolder
import net.wEnhancement.gui.CubeGuiType
import net.wEnhancement.gui.GuiFrameRenderer
import net.wEnhancement.gui.SelectionCubeLayout
import net.wEnhancement.potential.PendingCubeSelection
import org.bukkit.Material
import org.bukkit.entity.Player
import org.bukkit.inventory.EquipmentSlot
import org.bukkit.inventory.ItemStack


object SelectionCubeGui {
    fun open(player: Player, cube: CubeDefinition, hand: EquipmentSlot, layout: SelectionCubeLayout, rerollButton: ItemStack) {
        val holder = CubeGuiHolder(CubeGuiType.SELECTION, cube, hand)
        val inventory = GuiFrameRenderer.create(holder, layout.size, layout.title)
        holder.bind(inventory)

        GuiFrameRenderer.fillDefaultBackground(inventory, setOf(layout.equipmentSlot))
        inventory.setItem(layout.rerollSlot, rerollButton)
        player.openInventory(inventory)
    }

    fun showSelection(
        player: Player,
        cube: CubeDefinition,
        hand: EquipmentSlot,
        layout: SelectionCubeLayout,
        pending: PendingCubeSelection,
        equipment: ItemStack,
        oldPreview: ItemStack,
        newPreview: ItemStack,
        rerollButton: ItemStack,
    ) {
        val holder = CubeGuiHolder(
            CubeGuiType.SELECTION,
            cube,
            hand,
            pendingSelection = pending,
            blackSelectionEquipment = equipment
        )
        val inventory = GuiFrameRenderer.create(holder, layout.size, layout.selectionTitle)
        holder.bind(inventory)

        GuiFrameRenderer.fillDefaultBackground(inventory, emptySet())
        inventory.setItem(layout.oldSlot, oldPreview)
        inventory.setItem(layout.newSlot, newPreview)
        inventory.setItem(layout.keepOldSlot, GuiFrameRenderer.named(Material.RED_STAINED_GLASS_PANE, "&cKeep Old"))
        inventory.setItem(layout.applyNewSlot, GuiFrameRenderer.named(Material.LIME_STAINED_GLASS_PANE, "&aApply New"))
        inventory.setItem(layout.rerollSlot, rerollButton)

        player.openInventory(inventory)
    }
}
