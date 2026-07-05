package net.wEnhancement.gui

import net.wEnhancement.cube.CubeDefinition
import net.wEnhancement.potential.PendingCubeSelection
import net.wEnhancement.util.Text
import org.bukkit.Bukkit
import org.bukkit.Material
import org.bukkit.entity.Player
import org.bukkit.inventory.EquipmentSlot
import org.bukkit.inventory.ItemStack

object BlackCubeGui {
    const val SIZE = 54

    const val OLD_SLOT = 21
    const val NEW_SLOT = 23
    const val KEEP_OLD_SLOT = 30
    const val APPLY_NEW_SLOT = 32

    const val EQUIPMENT_SLOT = 22
    const val REROLL_SLOT = 40

    private val CORNER_SLOTS = setOf(0, 8, 45, 53)

    fun open(player: Player, cube: CubeDefinition, hand: EquipmentSlot, rerollButton: ItemStack) {
        val holder = CubeGuiHolder(CubeGuiType.BLACK, cube, hand)
        val inventory = Bukkit.createInventory(holder, SIZE, Text.color("&8Black Cube"))
        holder.bind(inventory)

        fillBackground(inventory.contents.size) { slot ->
            if(slot == EQUIPMENT_SLOT) return@fillBackground null
            if(slot in CORNER_SLOTS) named(Material.WHITE_STAINED_GLASS_PANE, " ")
            else named(Material.GRAY_STAINED_GLASS_PANE, " ")
        }.forEachIndexed { slot, item ->
            if(item != null) inventory.setItem(slot, item)
        }

        inventory.setItem(REROLL_SLOT, rerollButton)
        player.openInventory(inventory)
    }

    fun showSelection(
        player: Player,
        cube: CubeDefinition,
        hand: EquipmentSlot,
        pending: PendingCubeSelection,
        equipment: ItemStack,
        oldPreview: ItemStack,
        newPreview: ItemStack,
        rerollButton: ItemStack
    ) {
        val holder = CubeGuiHolder(
            CubeGuiType.BLACK,
            cube,
            hand,
            pendingSelection = pending,
            blackSelectionEquipment = equipment
        )
        val inventory = Bukkit.createInventory(holder, SIZE, Text.color("&8Black Cube Selection"))
        holder.bind(inventory)

        fillBackground(inventory.contents.size) { slot ->
            if(slot in CORNER_SLOTS) named(Material.WHITE_STAINED_GLASS_PANE, " ")
            else named(Material.GRAY_STAINED_GLASS_PANE, " ")
        }.forEachIndexed { slot, item ->
            if(item != null) inventory.setItem(slot, item)
        }

        inventory.setItem(OLD_SLOT, oldPreview)
        inventory.setItem(NEW_SLOT, newPreview)
        inventory.setItem(KEEP_OLD_SLOT, named(Material.RED_STAINED_GLASS_PANE, "&cKeep Old"))
        inventory.setItem(APPLY_NEW_SLOT, named(Material.LIME_STAINED_GLASS_PANE, "&aApply New"))
        inventory.setItem(REROLL_SLOT, rerollButton)

        player.openInventory(inventory)
    }

    private fun fillBackground(size: Int, itemAt: (Int) -> ItemStack?): List<ItemStack?> {
        return List(size) { slot -> itemAt(slot) }
    }

    private fun named(material: Material, name: String): ItemStack {
        val item = ItemStack(material)
        val meta = item.itemMeta ?: return item
        meta.setDisplayName(Text.color(name))
        item.itemMeta = meta
        return item
    }
}
