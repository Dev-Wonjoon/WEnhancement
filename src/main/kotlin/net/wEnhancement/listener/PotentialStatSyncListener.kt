package net.wEnhancement.listener

import net.wEnhancement.WEnhancement
import org.bukkit.entity.Player
import org.bukkit.event.EventHandler
import org.bukkit.event.Listener
import org.bukkit.event.inventory.InventoryClickEvent
import org.bukkit.event.inventory.InventoryCloseEvent
import org.bukkit.event.inventory.InventoryDragEvent
import org.bukkit.event.player.PlayerItemHeldEvent
import org.bukkit.event.player.PlayerJoinEvent
import org.bukkit.event.player.PlayerQuitEvent
import org.bukkit.event.player.PlayerSwapHandItemsEvent
import org.bukkit.scheduler.BukkitTask
import java.util.UUID

class PotentialStatSyncListener(
    private val plugin: WEnhancement
) : Listener {
    private val pendingTasks = mutableMapOf<UUID, BukkitTask>()

    @EventHandler
    fun onPlayerJoin(event: PlayerJoinEvent) {
        schedule(event.player)
    }

    @EventHandler
    fun onPlayerQuit(event: PlayerQuitEvent) {
        pendingTasks.remove(event.player.uniqueId)?.cancel()
        plugin.ecoStatApplier.clear(event.player)
    }

    @EventHandler
    fun onInventoryClick(event: InventoryClickEvent) {
        schedule(event.whoClicked as? Player ?: return)
    }

    @EventHandler
    fun onInventoryDrag(event: InventoryDragEvent) {
        schedule(event.whoClicked as? Player ?: return)
    }

    @EventHandler
    fun onInventoryClose(event: InventoryCloseEvent) {
        schedule(event.player as? Player ?: return)
    }

    @EventHandler
    fun onPlayerItemHeld(event: PlayerItemHeldEvent) {
        schedule(event.player)
    }

    @EventHandler
    fun onPlayerSwapHandItems(event: PlayerSwapHandItemsEvent) {
        schedule(event.player)
    }

    private fun schedule(player: Player) {
        val delay = plugin.config.getLong("sync.debounce-ticks", 2L).coerceAtLeast(1L)
        pendingTasks.remove(player.uniqueId)?.cancel()
        pendingTasks[player.uniqueId] = plugin.server.scheduler.runTaskLater(plugin, Runnable {
            pendingTasks.remove(player.uniqueId)
            if (player.isOnline) {
                plugin.ecoStatApplier.refresh(player)
            }
        }, delay)
    }
}
