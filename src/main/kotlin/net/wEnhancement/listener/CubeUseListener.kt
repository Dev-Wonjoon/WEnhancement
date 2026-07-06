package net.wEnhancement.listener

import net.wEnhancement.WEnhancement
import net.wEnhancement.cube.CubeBehavior
import net.wEnhancement.gui.cube.SelectionCubeGui
import net.wEnhancement.gui.cube.RerollCubeGui
import net.wEnhancement.gui.cube.LockingCubeGui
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
            plugin.unlockGui.open(
                event.player, unlock, hand, plugin.guiLayoutRegistry.unlock)
            return
        }

        val cube = plugin.cubeItemService.readCubeDefinition(item) ?: return

        event.isCancelled = true



        when(cube.behavior) {
            CubeBehavior.REROLL -> {
                val hand = event.hand ?: return
                RerollCubeGui.open(
                    player,
                    cube,
                    hand,
                    plugin.guiLayoutRegistry.rerollCube,
                    plugin.guiItemRegistry.rerollButton()
                )
            }

            CubeBehavior.CHOOSE_OLD_OR_NEW -> {
                val hand = event.hand ?: return
                SelectionCubeGui.open(
                    player,
                    cube,
                    hand,
                    plugin.guiLayoutRegistry.selectionCube,
                    plugin.guiItemRegistry.rerollButton()
                )
            }

            CubeBehavior.LOCKED_LINE_REROLL -> {
                val hand = event.hand ?: return
                LockingCubeGui.open(
                    player,
                    cube,
                    hand,
                    plugin.guiLayoutRegistry.lockingCube,
                    plugin.guiItemRegistry.rerollButton()
                )
            }
        }
    }
}
