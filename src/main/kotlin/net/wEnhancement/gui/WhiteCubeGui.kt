package net.wEnhancement.gui

import net.wEnhancement.cube.CubeDefinition
import net.wEnhancement.potential.RolledPotential
import net.wEnhancement.util.Text
import org.bukkit.Bukkit
import org.bukkit.Material
import org.bukkit.entity.Player
import org.bukkit.inventory.EquipmentSlot
import org.bukkit.inventory.Inventory
import org.bukkit.inventory.ItemStack

object WhiteCubeGui {
    const val SIZE = 54
    const val EQUIPMENT_SLOT = 22
    const val REROLL_SLOT = 40

    private val CORNER_SLOTS = setOf(0, 8, 45, 53)
    private val LOCK_SLOTS = mapOf(
        15 to 0,
        24 to 1,
        33 to 2,
    )

    fun open(player: Player, cube: CubeDefinition, hand: EquipmentSlot, rerollButton: ItemStack) {
        val holder = CubeGuiHolder(CubeGuiType.WHITE, cube, hand)
        val inventory = Bukkit.createInventory(holder, SIZE, Text.color("&fWhite Cube"))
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
        updateLockButtons(inventory, null, emptySet())
        player.openInventory(inventory)
    }

    fun updateLockButtons(
        inventory: Inventory,
        potential: RolledPotential?,
        lockedLineIndexes: Set<Int>
    ) {
        for ((slot, lineIndex) in LOCK_SLOTS) {
            val lineNumber = lineIndex + 1
            val item = when {
                potential == null || lineIndex !in potential.lines.indices -> {
                    named(Material.BLACK_STAINED_GLASS_PANE, "&8Line $lineNumber")
                }

                lineIndex in lockedLineIndexes -> {
                    named(Material.YELLOW_STAINED_GLASS_PANE, "&eLocked Line $lineNumber")
                }

                else -> {
                    named(Material.LIME_STAINED_GLASS_PANE, "&aUnlocked Line $lineNumber")
                }
            }

            inventory.setItem(slot, item)
        }
    }

    fun lineIndexForSlot(slot: Int): Int? {
        return LOCK_SLOTS[slot]
    }

    private fun named(material: Material, name: String): ItemStack {
        val item = ItemStack(material)
        val meta = item.itemMeta ?: return item
        meta.setDisplayName(Text.color(name))
        item.itemMeta = meta
        return item
    }
}
