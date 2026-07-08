package net.wEnhancement.gui.cube

import net.wEnhancement.WEnhancement
import net.wEnhancement.cube.RerollCubeActionService
import net.wEnhancement.gui.CubeActionHelper
import net.wEnhancement.gui.CubeGuiHolder
import net.wEnhancement.logging.CubeRollLogEvent
import net.wEnhancement.logging.CubeRollLogEventType
import net.wEnhancement.options.ItemTypeDetector
import net.wEnhancement.potential.RolledPotential
import org.bukkit.entity.Player
import org.bukkit.event.inventory.InventoryClickEvent

class LockingCubeController(
    private val plugin: WEnhancement,
    private val actionHelper: CubeActionHelper,
) {
    private val layout
        get() = plugin.guiLayoutRegistry.lockingCube

    fun handleClick(
        event: InventoryClickEvent,
        holder: CubeGuiHolder,
        rawSlot: Int
    ) {
        val layout = layout
        if(rawSlot == layout.equipmentSlot) {
            return
        }

        event.isCancelled = true

        val player = event.whoClicked as? Player ?: return
        val equipment = event.inventory.getItem(layout.equipmentSlot)

        if(equipment == null || equipment.type.isAir) {
            player.sendMessage("Put equipment in the slot.")
            return
        }

        if(plugin.potentialStore.hasPendingSelection(equipment)) {
            player.sendMessage("Resolve the pending cube result first.")
            return
        }

        val currentPotential = plugin.potentialStore.readPotential(equipment)
        if(currentPotential == null) {
            player.sendMessage("This equipment has no potential yet.")
            return
        }

        val clickedLineIndex = layout.lockSlots[rawSlot]
        if(clickedLineIndex != null) {
            handleLockToggleClick(
                event,
                holder,
                currentPotential,
                clickedLineIndex,
                player
            )
            return
        }

        if(rawSlot != layout.rerollSlot) {
            return
        }

        if(!holder.cube.canUseOnGrade(currentPotential.grade)) {
            player.sendMessage("This cube cannot be used on that grade.")
            return
        }

        val lockedLineIndexes = holder.lockedLineIndexes
            .filter { index -> index in currentPotential.lines.indices }
            .toSet()

        if(lockedLineIndexes.size >= currentPotential.lines.size) {
            player.sendMessage("At least one line must remain unlocked.")
            return
        }

        val itemType = ItemTypeDetector.detect(equipment)
        if(itemType == null) {
            player.sendMessage("This item type cannot use potentials yet.")
            return
        }

        val finalGrade = plugin.cubeRegistry.rollFinalGrade(
            cube = holder.cube,
            currentGrade = currentPotential.grade
        )

        val basePotential = currentPotential.copy(grade = finalGrade)
        val newPotential = plugin.potentialRoller.rerollUnlockedLines(
            current = basePotential,
            itemType = itemType,
            lockedLineIndexes = lockedLineIndexes,
            allowDuplicateOptions = true
        )

        if(newPotential == null) {
            player.sendMessage("No available potential options.")
            return
        }

        val consumeAmount = holder.cube.getLockingCubeConsumeAmount(lockedLineIndexes.size)
        if(!actionHelper.hasEnoughCubeInHand(player, holder.hand, consumeAmount)) {
            player.sendMessage("Not enough cubes.")
            return
        }

        actionHelper.runRerollAnimation(
            player = player,
            holder = holder,
            inventory = event.inventory,
            gradeUp = finalGrade != currentPotential.grade
        ) {
            if(!actionHelper.consumeCubeInHand(player, holder.hand, consumeAmount)) {
                player.sendMessage("Not enough cubes.")
                return@runRerollAnimation
            }

            plugin.potentialStore.writePotential(equipment, newPotential)
            plugin.potentialLoreRenderer.render(equipment, newPotential)
            plugin.cubeRollLogger.enqueue(
                CubeRollLogEvent(
                    playerUuid = player.uniqueId,
                    playerName = player.name,
                    eventType = CubeRollLogEventType.LOCKING_APPLY,
                    cubeId = holder.cube.id,
                    cubeBehavior = holder.cube.behavior.name,
                    itemType = itemType.name,
                    equipmentMaterial = equipment.type.name,
                    beforePotential = currentPotential,
                    afterPotential = newPotential,
                    consumeAmount = consumeAmount,
                    lockedLines = lockedLineIndexes.size
                )
            )

            val validLockedLineIndexes = holder.lockedLineIndexes
                .filter { index -> index in newPotential.lines.indices }
                .toSet()

            holder.lockedLineIndexes = validLockedLineIndexes
            event.inventory.setItem(layout.equipmentSlot, equipment)
            LockingCubeGui.updateLockButtons(event.inventory, layout, newPotential, validLockedLineIndexes)

            player.sendMessage("Unlocked potential lines have been rerolled.")
        }
    }

    private fun handleLockToggleClick(
        event: InventoryClickEvent,
        holder: CubeGuiHolder,
        currentPotential: RolledPotential,
        lineIndex: Int,
        player: Player
    ) {
        if(lineIndex !in currentPotential.lines.indices) {
            player.sendMessage("That potential line does not exist.")
            return
        }

        val lockedLineIndexes = holder.lockedLineIndexes.toMutableSet()
        if(lineIndex in lockedLineIndexes) {
            lockedLineIndexes.remove(lineIndex)
        } else {
            if(lockedLineIndexes.size >= holder.cube.maxLockedLines) {
                player.sendMessage("You cannot lock more lines.")
                return
            }

            if(lockedLineIndexes.size + 1 >= currentPotential.lines.size) {
                player.sendMessage("At least one line must remain unlocked.")
                return
            }

            lockedLineIndexes.add(lineIndex)
        }

        holder.lockedLineIndexes = lockedLineIndexes
        LockingCubeGui.updateLockButtons(
            event.inventory,
            layout,
            currentPotential,
            holder.lockedLineIndexes
        )
    }
}