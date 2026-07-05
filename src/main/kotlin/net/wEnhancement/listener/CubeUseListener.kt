package net.wEnhancement.listener

import net.wEnhancement.WEnhancement
import net.wEnhancement.cube.CubeBehavior
import net.wEnhancement.gui.BlackCubeGui
import net.wEnhancement.gui.RedCubeGui
import net.wEnhancement.gui.WhiteCubeGui
import org.bukkit.event.EventHandler
import org.bukkit.event.Listener
import org.bukkit.event.block.Action
import org.bukkit.event.player.PlayerInteractEvent

class CubeUseListener(
    private val plugin: WEnhancement
) : Listener {

    @EventHandler
    fun onPlayerInteract(event: PlayerInteractEvent) {
        val action = event.action
        if (action != Action.RIGHT_CLICK_AIR && action != Action.RIGHT_CLICK_BLOCK) {
            return
        }

        val item = event.item ?: return
        val player = event.player

        val unlock = plugin.unlockItemService.readUnlockDefinition(item)
        if(unlock != null) {
            event.isCancelled = true
            val hand = event.hand ?: return
            plugin.unlockGui.open(event.player, unlock, hand)
            return
        }

        val cube = plugin.cubeItemService.readCubeDefinition(item) ?: return

        event.isCancelled = true



        when(cube.behavior) {
            CubeBehavior.REROLL -> {
                val hand = event.hand ?: return
                RedCubeGui.open(player, cube, hand, plugin.guiItemRegistry.rerollButton())
            }

            CubeBehavior.CHOOSE_OLD_OR_NEW -> {
                val hand = event.hand ?: return
                BlackCubeGui.open(player, cube, hand, plugin.guiItemRegistry.rerollButton())
            }

            CubeBehavior.LOCKED_LINE_REROLL -> {
                val hand = event.hand ?: return
                WhiteCubeGui.open(player, cube, hand, plugin.guiItemRegistry.rerollButton())
            }
        }
    }
}
