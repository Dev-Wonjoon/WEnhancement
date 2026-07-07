package net.wEnhancement.gui.cube

import net.wEnhancement.WEnhancement
import net.wEnhancement.gui.CubeActionHelper
import net.wEnhancement.gui.CubeGuiHolder
import net.wEnhancement.logging.CubeRollLogEvent
import net.wEnhancement.logging.CubeRollLogEventType
import net.wEnhancement.options.ItemTypeDetector
import org.bukkit.entity.Player
import org.bukkit.event.inventory.InventoryClickEvent

class RerollCubeController(
    private val plugin: WEnhancement,
    private val actionHelper: CubeActionHelper
) {
    private val layout
        get() = plugin.guiLayoutRegistry.rerollCube

    fun handleClick(
        event: InventoryClickEvent,
        holder: CubeGuiHolder,
        rawSlot: Int,
    ) {
        val layout = layout

        if(rawSlot == layout.equipmentSlot) {
            return
        }

        event.isCancelled = true

        if(rawSlot != layout.rerollSlot) return

        val player = event.whoClicked as? Player ?: return
        val equipment = player.inventory.getItem(layout.equipmentSlot)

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

        if(!holder.cube.canUseOnGrade(currentPotential.grade)) {
            player.sendMessage("This cube cannot be used on that grade.")
            return
        }

        val itemType = ItemTypeDetector.detect(equipment)
        if(itemType == null) {
            player.sendMessage("This item type cannot use potentials yet.")
            return
        }

        val finalGrade = plugin.cubeRegistry.rollFinalGrade(
            cube = holder.cube,
            currentGrade = currentPotential.grade,
        )

        val newPotential = plugin.potentialRoller.roll(
            grade = finalGrade,
            itemType = itemType,
            lineCount = currentPotential.lines.size,
            allowDuplicateOptions = true
        )

        if(newPotential == null) {
            player.sendMessage("No available potential options.")
            return
        }

        if(!actionHelper.hasEnoughCubeInHand(player, holder.hand, holder.cube.consume)) {
            player.sendMessage("Not enough cubes.")
            return
        }

        actionHelper.runRerollAnimation(
            player = player,
            holder = holder,
            inventory = event.inventory,
            gradeUp = finalGrade != currentPotential.grade
        ) {
            if(!actionHelper.consumeCubeInHand(player, holder.hand, holder.cube.consume)) {
                player.sendMessage("Not enough cubes.")
                return@runRerollAnimation
            }

            plugin.potentialStore.writePotential(equipment, newPotential)
            plugin.potentialLoreRenderer.render(equipment, newPotential)

            plugin.cubeRollLogService.enqueue(
                CubeRollLogEvent(
                    playerUuid = player.uniqueId,
                    playerName = player.name,
                    eventType = CubeRollLogEventType.REROLL_APPLY,
                    cubeId = holder.cube.id,
                    cubeBehavior = holder.cube.behavior.name,
                    itemType = itemType.name,
                    equipmentMaterial = equipment.type.name,
                    beforePotential = currentPotential,
                    afterPotential = newPotential,
                    consumeAmount = holder.cube.consume
                )
            )

            event.inventory.setItem(layout.equipmentSlot, equipment)
            player.sendMessage("Potential has been rerolled.")
        }
    }
}