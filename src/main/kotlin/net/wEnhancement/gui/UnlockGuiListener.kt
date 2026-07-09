package net.wEnhancement.gui

import net.wEnhancement.WEnhancement
import net.wEnhancement.logging.CubeRollEventPublisher
import net.wEnhancement.logging.CubeRollLogEvent
import net.wEnhancement.logging.CubeRollLogEventType
import net.wEnhancement.options.ItemTypeDetector
import org.bukkit.Material
import org.bukkit.entity.Player
import org.bukkit.event.EventHandler
import org.bukkit.event.Listener
import org.bukkit.event.inventory.InventoryClickEvent
import org.bukkit.event.inventory.InventoryCloseEvent
import org.bukkit.inventory.EquipmentSlot
import org.bukkit.inventory.ItemStack

class UnlockGuiListener(
    private val plugin: WEnhancement,
    private val cubeRollEventPublisher: CubeRollEventPublisher,
) : Listener {

    @EventHandler
    fun onInventoryClick(event: InventoryClickEvent) {
        val layout = plugin.guiLayoutRegistry.unlock
        val holder = event.inventory.holder as? UnlockGuiHolder ?: return
        val rawSlot = event.rawSlot

        if(rawSlot < 0 || rawSlot >= event.inventory.size) return

        if(rawSlot == layout.equipmentSlot) return

        event.isCancelled = true

        val player = event.whoClicked as? Player ?: return
        val equipment = event.inventory.getItem(layout.equipmentSlot)

        if(equipment == null || equipment.type.isAir) {
            player.sendMessage("?λ퉬瑜??ｌ뼱二쇱꽭??")
            return
        }

        if(plugin.potentialStore.hasPotential(equipment)) {
            player.sendMessage("?대? ?좎옱?λ젰??遺?щ맂 ?λ퉬?낅땲?? ")
            return
        }

        val itemType = ItemTypeDetector.detect(equipment)
        if(itemType == null) {
            player.sendMessage("This item type cannot use potentials yet.")
            return
        }

        val potential = plugin.potentialRoller.roll(
            grade = holder.unlock.initialGrade,
            itemType = itemType,
            lineCount = holder.unlock.lineCount,
            allowDuplicateOptions = true
        )

        if(potential == null) {
            player.sendMessage("?ъ슜 媛?ν븳 ?듭뀡 ???遺議깊빀?덈떎.")
            return
        }

        if(!consumeUnlockInHand(player, holder.hand, 1)) {
            player.sendMessage("?좎옱?λ젰 遺??二쇰Ц?쒓? 遺議깊빀?덈떎.")
            return
        }

        plugin.potentialStore.writePotential(equipment, potential)
        plugin.potentialLoreRenderer.render(equipment, potential)
        cubeRollEventPublisher.publish(
            CubeRollLogEvent(
                playerUuid = player.uniqueId,
                playerName = player.name,
                eventType = CubeRollLogEventType.UNLOCK_APPLY,
                unlockId = holder.unlock.id,
                itemType = itemType.name,
                equipmentMaterial = equipment.type.name,
                afterPotential = potential,
                consumeAmount = 1,
            )
        )

        event.inventory.setItem(layout.equipmentSlot, null)
        InventoryReturn.giveOrStore(plugin, player, equipment)

        player.closeInventory()
        player.sendMessage("?좎옱?λ젰??遺?ы뻽?듬땲??")
    }

    @EventHandler
    fun onInventoryClose(event: InventoryCloseEvent) {
        val layout = plugin.guiLayoutRegistry.unlock
        val holder = event.inventory.holder as? UnlockGuiHolder ?: return
        val item = event.inventory.getItem(layout.equipmentSlot)

        val player = event.player as? Player ?: return

        InventoryReturn.giveOrStore(plugin, player, item)
        event.inventory.setItem(layout.equipmentSlot, null)
    }

    private fun consumeUnlockInHand(player: Player, hand: EquipmentSlot, amount: Int): Boolean {
        val item = when (hand) {
            EquipmentSlot.HAND -> player.inventory.itemInMainHand
            EquipmentSlot.OFF_HAND -> player.inventory.itemInOffHand
            else -> return false
        }

        if(!plugin.unlockItemService.isUnlockItem(item)) return false
        if(item.amount < amount) return false

        val newAmount = item.amount - amount
        val replacement = if(newAmount <= 0) ItemStack(Material.AIR) else item.also { it.amount = newAmount }

        when (hand) {
            EquipmentSlot.HAND -> player.inventory.setItemInMainHand(replacement)
            EquipmentSlot.OFF_HAND -> player.inventory.setItemInOffHand(replacement)
        }
        return true
    }
}
