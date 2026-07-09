package net.wEnhancement.gui.cube

import net.wEnhancement.cube.RerollCubeCommand
import net.wEnhancement.cube.RerollCubeController
import net.wEnhancement.cube.RerollCubeResponse
import net.wEnhancement.gui.CubeActionHelper
import net.wEnhancement.gui.CubeGuiHandler
import net.wEnhancement.gui.CubeGuiHolder
import net.wEnhancement.gui.GuiLayoutRegistry
import net.wEnhancement.logging.CubeRollEventPublisher
import net.wEnhancement.lore.PotentialLoreRenderer
import net.wEnhancement.options.ItemTypeDetector
import net.wEnhancement.potential.PotentialPdcStore
import org.bukkit.entity.Player
import org.bukkit.event.inventory.InventoryClickEvent

class RerollGuiHandler(
    private val layoutRegistry: GuiLayoutRegistry,
    private val potentialStore: PotentialPdcStore,
    private val potentialLoreRenderer: PotentialLoreRenderer,
    private val cubeRollEventPublisher: CubeRollEventPublisher,
    private val actionHelper: CubeActionHelper,
    private val controller: RerollCubeController,
) : CubeGuiHandler {
    private val layout
        get() = layoutRegistry.rerollCube

    override fun handleClick(
        event: InventoryClickEvent,
        holder: CubeGuiHolder,
        rawSlot: Int
    ) {
        val layout = layout

        if (rawSlot == layout.equipmentSlot) {
            return
        }

        event.isCancelled = true
        if (rawSlot != layout.rerollSlot) return

        val player = event.whoClicked as? Player ?: return
        val equipment = event.inventory.getItem(layout.equipmentSlot)

        if (equipment == null || equipment.type.isAir) {
            player.sendMessage("Put equipment in the slot.")
            return
        }

        val response = controller.reroll(
            RerollCubeCommand(
                cube = holder.cube,
                currentPotential = potentialStore.readPotential(equipment),
                hasPendingSelection = potentialStore.hasPendingSelection(equipment),
                itemType = ItemTypeDetector.detect(equipment),
                hasEnoughCubes = actionHelper.hasEnoughCubeInHand(
                    player = player,
                    hand = holder.hand,
                    amount = holder.cube.consume,
                ),
                equipmentMaterial = equipment.type.name,
            )
        )

        when (response) {
            RerollCubeResponse.PendingSelectionExists -> player.sendMessage("Resolve the pending cube result first.")
            RerollCubeResponse.NoPotential -> player.sendMessage("This equipment has no potential yet.")
            RerollCubeResponse.CubeCannotUseOnGrade -> player.sendMessage("This cube cannot be used on that grade.")
            RerollCubeResponse.UnsupportedItemType -> player.sendMessage("This item type cannot use potentials yet.")
            RerollCubeResponse.NotEnoughCubes -> player.sendMessage("Not enough cubes.")
            RerollCubeResponse.NoAvailableOptions -> player.sendMessage("No available potential options.")
            is RerollCubeResponse.Success -> applySuccessfulReroll(event, holder, player, response)
        }
    }

    private fun applySuccessfulReroll(
        event: InventoryClickEvent,
        holder: CubeGuiHolder,
        player: Player,
        response: RerollCubeResponse.Success,
    ) {
        val layout = layout
        val equipment = event.inventory.getItem(layout.equipmentSlot) ?: return

        actionHelper.runRerollAnimation(
            player = player,
            holder = holder,
            inventory = event.inventory,
            gradeUp = response.gradeUp,
        ) {
            if (!actionHelper.consumeCubeInHand(player, holder.hand, response.consumeAmount)) {
                player.sendMessage("Not enough cubes.")
                return@runRerollAnimation
            }

            potentialStore.writePotential(equipment, response.afterPotential)
            potentialLoreRenderer.render(equipment, response.afterPotential)

            event.inventory.setItem(layout.equipmentSlot, equipment)
            player.sendMessage("Potential has been rerolled.")

            cubeRollEventPublisher.publish(
                response.logSnapshot.toEvent(
                    playerUuid = player.uniqueId,
                    playerName = player.name,
                )
            )
        }
    }
}
