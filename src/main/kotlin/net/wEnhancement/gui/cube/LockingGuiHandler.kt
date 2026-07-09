package net.wEnhancement.gui.cube

import net.wEnhancement.cube.LockingCubeCommand
import net.wEnhancement.cube.LockingCubeController
import net.wEnhancement.cube.LockingCubeResponse
import net.wEnhancement.cube.LockingLineToggleCommand
import net.wEnhancement.cube.LockingLineToggleResponse
import net.wEnhancement.gui.CubeActionHelper
import net.wEnhancement.gui.CubeGuiHandler
import net.wEnhancement.gui.CubeGuiHolder
import net.wEnhancement.gui.GuiLayoutRegistry
import net.wEnhancement.logging.CubeRollEventPublisher
import net.wEnhancement.lore.PotentialLoreRenderer
import net.wEnhancement.options.ItemTypeDetector
import net.wEnhancement.potential.PotentialPdcStore
import net.wEnhancement.potential.RolledPotential
import org.bukkit.entity.Player
import org.bukkit.event.inventory.InventoryClickEvent

class LockingGuiHandler(
    private val layoutRegistry: GuiLayoutRegistry,
    private val potentialStore: PotentialPdcStore,
    private val potentialLoreRenderer: PotentialLoreRenderer,
    private val cubeRollEventPublisher: CubeRollEventPublisher,
    private val actionHelper: CubeActionHelper,
    private val controller: LockingCubeController,
) : CubeGuiHandler {
    private val layout
        get() = layoutRegistry.lockingCube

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

        val player = event.whoClicked as? Player ?: return
        val equipment = event.inventory.getItem(layout.equipmentSlot)

        if (equipment == null || equipment.type.isAir) {
            player.sendMessage("Put equipment in the slot.")
            return
        }

        val currentPotential = potentialStore.readPotential(equipment)

        val clickedLineIndex = layout.lockSlots[rawSlot]
        if (clickedLineIndex != null) {
            if (currentPotential == null) {
                player.sendMessage("This equipment has no potential yet.")
                return
            }

            handleLockToggleClick(event, holder, currentPotential, clickedLineIndex, player)
            return
        }

        if (rawSlot != layout.rerollSlot) {
            return
        }

        val lockedLineIndexes = currentPotential
            ?.let { potential ->
                holder.lockedLineIndexes
                    .filter { index -> index in potential.lines.indices }
                    .toSet()
            }
            ?: holder.lockedLineIndexes

        val consumeAmount = holder.cube.getLockingCubeConsumeAmount(lockedLineIndexes.size)
        val response = controller.reroll(
            LockingCubeCommand(
                cube = holder.cube,
                currentPotential = currentPotential,
                hasPendingSelection = potentialStore.hasPendingSelection(equipment),
                itemType = ItemTypeDetector.detect(equipment),
                lockedLineIndexes = holder.lockedLineIndexes,
                hasEnoughCubes = actionHelper.hasEnoughCubeInHand(
                    player = player,
                    hand = holder.hand,
                    amount = consumeAmount,
                ),
                equipmentMaterial = equipment.type.name,
            )
        )

        when (response) {
            LockingCubeResponse.PendingSelectionExists -> player.sendMessage("Resolve the pending cube result first.")
            LockingCubeResponse.NoPotential -> player.sendMessage("This equipment has no potential yet.")
            LockingCubeResponse.CubeCannotUseOnGrade -> player.sendMessage("This cube cannot be used on that grade.")
            LockingCubeResponse.AllLinesLocked -> player.sendMessage("At least one line must remain unlocked.")
            LockingCubeResponse.UnsupportedItemType -> player.sendMessage("This item type cannot use potentials yet.")
            LockingCubeResponse.NotEnoughCubes -> player.sendMessage("Not enough cubes.")
            LockingCubeResponse.NoAvailableOptions -> player.sendMessage("No available potential options.")
            is LockingCubeResponse.Success -> applySuccessfulReroll(event, holder, player, response)
        }
    }

    private fun handleLockToggleClick(
        event: InventoryClickEvent,
        holder: CubeGuiHolder,
        currentPotential: RolledPotential,
        lineIndex: Int,
        player: Player,
    ) {
        when (
            val response = controller.toggleLockedLine(
                LockingLineToggleCommand(
                    cube = holder.cube,
                    currentPotential = currentPotential,
                    lockedLineIndexes = holder.lockedLineIndexes,
                    lineIndex = lineIndex,
                )
            )
        ) {
            LockingLineToggleResponse.LineDoesNotExist -> player.sendMessage("That potential line does not exist.")
            LockingLineToggleResponse.TooManyLockedLines -> player.sendMessage("You cannot lock more lines.")
            LockingLineToggleResponse.AllLinesLocked -> player.sendMessage("At least one line must remain unlocked.")
            is LockingLineToggleResponse.Success -> {
                holder.lockedLineIndexes = response.lockedLineIndexes
                LockingCubeGui.updateLockButtons(
                    event.inventory,
                    layout,
                    currentPotential,
                    holder.lockedLineIndexes,
                )
            }
        }
    }

    private fun applySuccessfulReroll(
        event: InventoryClickEvent,
        holder: CubeGuiHolder,
        player: Player,
        response: LockingCubeResponse.Success,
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

            val validLockedLineIndexes = response.lockedLineIndexes
                .filter { index -> index in response.afterPotential.lines.indices }
                .toSet()

            holder.lockedLineIndexes = validLockedLineIndexes
            event.inventory.setItem(layout.equipmentSlot, equipment)
            LockingCubeGui.updateLockButtons(event.inventory, layout, response.afterPotential, validLockedLineIndexes)

            cubeRollEventPublisher.publish(
                response.logSnapshot.toEvent(
                    playerUuid = player.uniqueId,
                    playerName = player.name,
                )
            )

            player.sendMessage("Unlocked potential lines have been rerolled.")
        }
    }
}
