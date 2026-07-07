package net.wEnhancement.gui

import net.wEnhancement.WEnhancement
import org.bukkit.Material
import org.bukkit.entity.Player
import org.bukkit.inventory.EquipmentSlot
import org.bukkit.inventory.Inventory
import org.bukkit.inventory.ItemStack
import java.util.UUID

class CubeActionHelper(
    private val plugin: WEnhancement
) {
    private val rerollCooldownUntil = mutableMapOf<UUID, Long>()

    fun runRerollAnimation(
        player: Player,
        holder: CubeGuiHolder,
        inventory: Inventory,
        gradeUp: Boolean,
        onComplete: () -> Unit
    ) {
        if(!tryStartRerollCooldown(player)) {
            return
        }

        plugin.guiAnimationService.play(
            player = player,
            holder = holder,
            inventory = inventory,
            animation = plugin.guiAnimationRegistry.animation(gradeUp),
            onComplete = onComplete
        )
    }

    fun hasEnoughCubeInHand(
        player: Player,
        hand: EquipmentSlot,
        amount: Int
    ): Boolean {
        val item = when(hand) {
            EquipmentSlot.HAND -> player.inventory.itemInMainHand
            EquipmentSlot.OFF_HAND -> player.inventory.itemInOffHand
            else -> return false
        }

        return plugin.cubeItemService.isCubeItem(item) && item.amount >= amount
    }

    fun consumeCubeInHand(
        player: Player,
        hand: EquipmentSlot,
        amount: Int
    ): Boolean {
        val item = when(hand) {
            EquipmentSlot.HAND -> player.inventory.itemInMainHand
            EquipmentSlot.OFF_HAND -> player.inventory.itemInOffHand
            else -> return false
        }

        if(!plugin.cubeItemService.isCubeItem(item)) return false
        if(item.amount < amount) return false

        val newAmount = item.amount - amount
        val replacement = if(newAmount <= 0) {
            ItemStack(Material.AIR)
        } else {
            item.also { it.amount = newAmount }
        }

        when(hand) {
            EquipmentSlot.HAND -> player.inventory.setItemInMainHand(replacement)
            EquipmentSlot.OFF_HAND -> player.inventory.setItemInOffHand(replacement)
        }

        return true
    }

    private fun tryStartRerollCooldown(player: Player): Boolean {
        val cooldownTicks = plugin.guiAnimationRegistry.cooldownTicks()
        if(cooldownTicks <= 0) return true

        val now = System.currentTimeMillis()
        val availableAt = rerollCooldownUntil[player.uniqueId] ?: 0L
        if(now < availableAt) {
            val remaining = ((availableAt - now) / 50L).coerceAtLeast(1L)
            player.sendMessage("Please wait ${remaining} tick(s) before rerolling again.")
            return false
        }

        rerollCooldownUntil[player.uniqueId] = now + cooldownTicks * 50L
        return true
    }
}