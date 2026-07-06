package net.wEnhancement.gui.cube

import net.wEnhancement.cube.CubeDefinition
import net.wEnhancement.gui.CubeGuiHolder
import net.wEnhancement.gui.CubeGuiType
import net.wEnhancement.gui.GuiFrameRenderer
import net.wEnhancement.gui.RerollCubeLayout
import org.bukkit.entity.Player
import org.bukkit.inventory.EquipmentSlot
import org.bukkit.inventory.ItemStack

object RerollCubeGui {
    fun open(
        player: Player,
        cube: CubeDefinition,
        hand: EquipmentSlot,
        layout: RerollCubeLayout,
        rerollButton: ItemStack
    ) {
        val holder = CubeGuiHolder(CubeGuiType.REROLL, cube, hand)
        val inventory = GuiFrameRenderer.create(holder, layout.size, layout.title)
        holder.bind(inventory)

        GuiFrameRenderer.fillDefaultBackground(
            inventory,
            skippedSlots = setOf(layout.equipmentSlot)
        )

        inventory.setItem(layout.rerollSlot, rerollButton)
        player.openInventory(inventory)
    }
}
