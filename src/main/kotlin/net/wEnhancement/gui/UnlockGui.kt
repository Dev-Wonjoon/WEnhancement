package net.wEnhancement.gui

import net.wEnhancement.unlock.UnlockDefinition
import net.wEnhancement.util.Text
import org.bukkit.Bukkit
import org.bukkit.Material
import org.bukkit.entity.Player
import org.bukkit.inventory.EquipmentSlot
import org.bukkit.inventory.ItemStack

class UnlockGui {
    companion object {
        const val SIZE = 54
        const val EQUIPMENT_SLOT = 22
        const val CONFIRM_SLOT = 40
        val CORNER_SLOTS = setOf(0, 8, 45, 53)
    }

    fun open(player: Player, unlock: UnlockDefinition, hand: EquipmentSlot) {
        val holder = UnlockGuiHolder(unlock, hand)

        val inventory = Bukkit.createInventory(
            holder,
            SIZE,
            "잠재 능력 부여"
        )

        holder.bind(inventory)

        for(slot in 0 until SIZE) {
            if(slot == EQUIPMENT_SLOT) continue

            inventory.setItem(
                slot,
                if(slot in CORNER_SLOTS) named(Material.WHITE_STAINED_GLASS_PANE, " ")
                else named(Material.GRAY_STAINED_GLASS_PANE, " ")
            )
        }

        inventory.setItem(CONFIRM_SLOT, named(Material.PLAYER_HEAD, "&e잠재 부여"))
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