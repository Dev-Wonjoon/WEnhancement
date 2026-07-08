package net.wEnhancement.cube

import net.wEnhancement.WEnhancement
import net.wEnhancement.gui.CubeActionHelper
import net.wEnhancement.gui.CubeGuiHolder
import net.wEnhancement.gui.GuiLayoutRegistry
import net.wEnhancement.logging.CubeRollLogEvent
import net.wEnhancement.logging.CubeRollLogEventType
import net.wEnhancement.logging.CubeRollLogger
import net.wEnhancement.lore.PotentialLoreRenderer
import net.wEnhancement.options.ItemTypeDetector
import net.wEnhancement.potential.PotentialPdcStore
import org.bukkit.entity.Player
import org.bukkit.event.inventory.InventoryClickEvent
import org.bukkit.inventory.ItemStack
import java.util.logging.Logger

class RerollCubeController(
    private val layoutRegistry: GuiLayoutRegistry,
    private val potentialStore: PotentialPdcStore,
    private val potentialLoreRenderer: PotentialLoreRenderer,
    private val cubeRollLogger: CubeRollLogger,
    private val pluginLogger: Logger,
    private val actionHelper: CubeActionHelper,
    private val rerollActionService: RerollCubeActionService
) {
    private val layout
        get() = layoutRegistry.rerollCube

    fun handleClick(
        event: InventoryClickEvent,
        holder: CubeGuiHolder,
        rawSlot: Int,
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

        val itemType = ItemTypeDetector.detect(equipment)

        val result = rerollActionService.reroll(
            RerollCubeActionInput(
                cube = holder.cube,
                currentPotential = potentialStore.readPotential(equipment),
                hasPendingSelection = potentialStore.hasPendingSelection(equipment),
                itemType = itemType,
                hasEnoughCubes = actionHelper.hasEnoughCubeInHand(
                    player = player,
                    hand = holder.hand,
                    amount = holder.cube.consume
                )
            )
        )

        when (result) {
            RerollCubeActionResult.PendingSelectionExists -> {
                player.sendMessage("Resolve the pending cube result first.")
            }

            RerollCubeActionResult.NoPotential -> {
                player.sendMessage("This equipment has no potential yet.")
            }

            RerollCubeActionResult.CubeCannotUseOnGrade -> {
                player.sendMessage("This cube cannot be used on that grade.")
            }

            RerollCubeActionResult.UnsupportedItemType -> {
                player.sendMessage("This item type cannot use potentials yet.")
            }

            RerollCubeActionResult.NotEnoughCubes -> {
                player.sendMessage("Not enough cubes.")
            }

            RerollCubeActionResult.NoAvailableOptions -> {
                player.sendMessage("No available potential options.")
            }

            is RerollCubeActionResult.Success -> {
                applySuccessfulReroll(event, holder, player, equipment, result)
            }
        }
    }

    private fun applySuccessfulReroll(
        event: InventoryClickEvent,
        holder: CubeGuiHolder,
        player: Player,
        equipment: ItemStack,
        result: RerollCubeActionResult.Success
    ) {
        val layout = layout

        actionHelper.runRerollAnimation(
            player = player,
            holder = holder,
            inventory = event.inventory,
            gradeUp = result.gradeUp
        ) {
            if (!actionHelper.consumeCubeInHand(player, holder.hand, result.consumeAmount)) {
                player.sendMessage("Not enough cubes.")
                return@runRerollAnimation
            }

            potentialStore.writePotential(equipment, result.afterPotential)
            potentialLoreRenderer.render(equipment, result.afterPotential)

            event.inventory.setItem(layout.equipmentSlot, equipment)
            player.sendMessage("Potential has been rerolled.")

            runCatching {
                cubeRollLogger.enqueue(
                    CubeRollLogEvent(
                        playerUuid = player.uniqueId,
                        playerName = player.name,
                        eventType = CubeRollLogEventType.REROLL_APPLY,
                        cubeId = holder.cube.id,
                        cubeBehavior = holder.cube.behavior.name,
                        itemType = result.itemType.name,
                        equipmentMaterial = equipment.type.name,
                        beforePotential = result.beforePotential,
                        afterPotential = result.afterPotential,
                        consumeAmount = result.consumeAmount
                    )
                )
            }.onFailure { error ->
                pluginLogger.warning("Failed to enqueue cube roll log: ${error.message}")
            }
        }
    }
}