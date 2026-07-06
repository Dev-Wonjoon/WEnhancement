package net.wEnhancement.gui

import net.wEnhancement.unlock.UnlockDefinition
import org.bukkit.Material
import org.bukkit.entity.Player
import org.bukkit.inventory.EquipmentSlot

class UnlockGui {
    fun open(
        player: Player,
        unlock: UnlockDefinition,
        hand: EquipmentSlot,
        layout: UnlockLayout
    ) {
        val holder = UnlockGuiHolder(unlock, hand)
        val inventory = GuiFrameRenderer.create(
            holder, layout.size, layout.title)
        holder.bind(inventory)

        GuiFrameRenderer.fillDefaultBackground(
            inventory,
            skippedSlots = setOf(layout.equipmentSlot)
        )

        inventory.setItem(
            layout.confirmSlot,
            GuiFrameRenderer.named(Material.RED_STAINED_GLASS_PANE, "&a잠재 부여")
        )

        player.openInventory(inventory)
    }
}