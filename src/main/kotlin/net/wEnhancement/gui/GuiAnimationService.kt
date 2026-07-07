package net.wEnhancement.gui

import net.wEnhancement.WEnhancement
import org.bukkit.entity.Player
import org.bukkit.inventory.Inventory
import org.bukkit.inventory.ItemStack

class GuiAnimationService(
    private val plugin: WEnhancement
) {
    fun play(
        player: Player,
        holder: CubeGuiHolder,
        inventory: Inventory,
        animation: GuiAnimation,
        onComplete: () -> Unit
    ) {
        if (!animation.enabled || animation.frames.isEmpty()) {
            onComplete()
            return
        }

        val affectedSlots = animation.frames
            .flatMap { frame -> frame.slots }
            .filter { slot -> slot >= 0 && slot < inventory.size }
            .distinct()

        val originalItems = affectedSlots.associateWith { slot ->
            inventory.getItem(slot)?.clone()
        }

        holder.animating = true
        holder.animationOriginalItems = originalItems

        var delay = 0L
        for (frame in animation.frames) {
            plugin.server.scheduler.runTaskLater(plugin, Runnable {
                if (!isStillRunning(player, holder, inventory)) {
                    return@Runnable
                }

                for (slot in frame.slots) {
                    if (slot in 0 until inventory.size) {
                        inventory.setItem(slot, frame.item.clone())
                    }
                }
            }, delay)

            delay += frame.ticks
        }

        plugin.server.scheduler.runTaskLater(plugin, Runnable {
            if (!isStillRunning(player, holder, inventory)) {
                return@Runnable
            }

            restore(inventory, originalItems)
            holder.animating = false
            holder.animationOriginalItems = emptyMap()
            onComplete()
        }, delay)
    }

    private fun isStillRunning(
        player: Player,
        holder: CubeGuiHolder,
        inventory: Inventory
    ): Boolean {
        return plugin.isEnabled &&
            player.isOnline &&
            holder.animating &&
            player.openInventory.topInventory == inventory
    }

    fun restore(
        inventory: Inventory,
        originalItems: Map<Int, ItemStack?>
    ) {
        for ((slot, item) in originalItems) {
            inventory.setItem(slot, item)
        }
    }

}
