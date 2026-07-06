package net.wEnhancement.listener

import net.wEnhancement.WEnhancement
import org.bukkit.event.EventHandler
import org.bukkit.event.Listener
import org.bukkit.event.player.PlayerJoinEvent

class ItemRecoveryListener(
    private val plugin: WEnhancement
) : Listener {
    @EventHandler
    fun onPlayerJoin(event: PlayerJoinEvent) {
        val restored = plugin.itemRecoveryService.restore(event.player)
        if (restored > 0) {
            event.player.sendMessage("Recovered $restored stored item(s).")
            plugin.ecoStatApplier.refresh(event.player)
        }
    }
}
