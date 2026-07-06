package net.wEnhancement.gui.cube

import net.wEnhancement.cube.CubeDefinition
import net.wEnhancement.gui.CubeGuiHolder
import net.wEnhancement.gui.CubeGuiType
import net.wEnhancement.gui.GuiFrameRenderer
import net.wEnhancement.gui.LockingCubeLayout
import net.wEnhancement.potential.RolledPotential
import net.wEnhancement.util.Text
import org.bukkit.Bukkit
import org.bukkit.Material
import org.bukkit.entity.Player
import org.bukkit.inventory.EquipmentSlot
import org.bukkit.inventory.Inventory
import org.bukkit.inventory.ItemStack
import kotlin.collections.iterator

object LockingCubeGui {
    fun open(
        player: Player,
        cube: CubeDefinition,
        hand: EquipmentSlot,
        layout: LockingCubeLayout,
        rerollButton: ItemStack
    ) {
        val holder = CubeGuiHolder(CubeGuiType.LOCKING, cube, hand)
        val inventory = GuiFrameRenderer.create(holder, layout.size, layout.title)
        holder.bind(inventory)

        GuiFrameRenderer.fillDefaultBackground(inventory, setOf(layout.equipmentSlot))
        inventory.setItem(layout.rerollSlot, rerollButton)
        updateLockButtons(inventory, layout, null, emptySet())

        player.openInventory(inventory)
    }

    fun updateLockButtons(
        inventory: Inventory,
        layout: LockingCubeLayout,
        potential: RolledPotential?,
        lockedLineIndexes: Set<Int>,
    ) {
        for((slot, lineIndex) in layout.lockSlots) {
            val lineNumber = lineIndex + 1
            val item = when {
                potential == null || lineIndex !in potential.lines.indices ->
                    GuiFrameRenderer.named(Material.BLACK_STAINED_GLASS_PANE, "&8Line $lineNumber")
                lineIndex in lockedLineIndexes ->
                    GuiFrameRenderer.named(Material.YELLOW_STAINED_GLASS_PANE, "&eLocked Line $lineNumber")
                else ->
                    GuiFrameRenderer.named(Material.LIME_STAINED_GLASS_PANE, "&aUnlocked Line $lineNumber")
            }

            inventory.setItem(slot, item)
        }
    }
}
