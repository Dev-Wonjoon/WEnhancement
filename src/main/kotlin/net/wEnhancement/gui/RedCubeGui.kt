package net.wEnhancement.gui

import net.wEnhancement.cube.CubeDefinition
import net.wEnhancement.util.Text
import org.bukkit.Bukkit
import org.bukkit.Material
import org.bukkit.entity.Player
import org.bukkit.inventory.EquipmentSlot
import org.bukkit.inventory.ItemStack

object RedCubeGui {
    const val SIZE = 54
    const val EQUIPMENT_SLOT = 22
    const val REROLL_SLOT = 40
    private val CORNER_SLOTS = setOf(0, 8, 45, 53)

    fun open(player: Player, cube: CubeDefinition, hand: EquipmentSlot, rerollButton: ItemStack) {
        val holder = CubeGuiHolder(CubeGuiType.RED, cube, hand)
        val inventory = Bukkit.createInventory(holder, SIZE, Text.color("&cRed Cube"))
        holder.bind(inventory)

        for (slot in 0 until SIZE) {
            if (slot == EQUIPMENT_SLOT) continue
            inventory.setItem(
                slot,
                if (slot in CORNER_SLOTS) named(Material.WHITE_STAINED_GLASS_PANE, " ")
                else named(Material.GRAY_STAINED_GLASS_PANE, " ")
            )
        }

        inventory.setItem(REROLL_SLOT, rerollButton)
        player.openInventory(inventory)
    }

    private fun named(material: Material, name: String): ItemStack {
        val item = ItemStack(material)
        val meta = item.itemMeta ?: return item
        meta.setDisplayName(Text.color(name))
        item.itemMeta = meta
        return item
    }
}
