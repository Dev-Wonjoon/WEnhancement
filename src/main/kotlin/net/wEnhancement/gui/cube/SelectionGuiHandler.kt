package net.wEnhancement.gui.cube

import net.wEnhancement.WEnhancement
import net.wEnhancement.cube.SelectionCubeCandidateCommand
import net.wEnhancement.cube.SelectionCubeCandidateResponse
import net.wEnhancement.cube.SelectionCubeChoice
import net.wEnhancement.cube.SelectionCubeController
import net.wEnhancement.cube.SelectionCubeSelectCommand
import net.wEnhancement.cube.SelectionCubeSelectResponse
import net.wEnhancement.gui.CubeActionHelper
import net.wEnhancement.gui.CubeGuiHandler
import net.wEnhancement.gui.CubeGuiHolder
import net.wEnhancement.gui.InventoryReturn
import net.wEnhancement.logging.CubeRollEventPublisher
import net.wEnhancement.logging.CubeRollLogEventType
import net.wEnhancement.options.ItemTypeDetector
import net.wEnhancement.potential.PendingCubeSelection
import org.bukkit.entity.Player
import org.bukkit.event.inventory.InventoryClickEvent
import org.bukkit.inventory.Inventory
import org.bukkit.inventory.ItemStack

class SelectionGuiHandler(
    private val plugin: WEnhancement,
    private val actionHelper: CubeActionHelper,
    private val controller: SelectionCubeController,
    private val cubeRollEventPublisher: CubeRollEventPublisher,
) : CubeGuiHandler {
    private val layout
        get() = plugin.guiLayoutRegistry.selectionCube

    override fun handleClick(
        event: InventoryClickEvent,
        holder: CubeGuiHolder,
        rawSlot: Int
    ) {
        if (holder.pendingSelection == null && rawSlot == layout.equipmentSlot) {
            schedulePendingSelectionResume(event, holder)
            return
        }

        event.isCancelled = true

        val player = event.whoClicked as? Player ?: return
        val pending = holder.pendingSelection
        if (pending != null) {
            val equipment = holder.selectionEquipment
            if (equipment == null || equipment.type.isAir) {
                player.closeInventory()
                return
            }

            handleSelectionResultClick(event, holder, player, equipment, pending, rawSlot)
            return
        }

        val equipment = event.inventory.getItem(layout.equipmentSlot)

        if (equipment == null || equipment.type.isAir) {
            player.sendMessage("Put equipment in the slot.")
            return
        }

        if (rawSlot != layout.rerollSlot) {
            return
        }

        val currentPotential = plugin.potentialStore.readPotential(equipment)
        if (currentPotential == null) {
            player.sendMessage("This equipment has no potential yet.")
            return
        }

        val existingPending = plugin.potentialStore.readPendingSelection(equipment)
        if (existingPending != null) {
            if (!isMatchingPending(existingPending, holder)) {
                player.sendMessage("Resolve the pending cube result first.")
                return
            }

            event.inventory.setItem(layout.equipmentSlot, null)
            openSelectionResult(player, holder, equipment, existingPending)
            return
        }

        val response = controller.generateCandidate(
            SelectionCubeCandidateCommand(
                cube = holder.cube,
                basePotential = currentPotential,
                itemType = ItemTypeDetector.detect(equipment),
                hasEnoughCubes = actionHelper.hasEnoughCubeInHand(
                    player = player,
                    hand = holder.hand,
                    amount = holder.cube.consume
                ),
                logEventType = CubeRollLogEventType.SELECTION_GENERATED,
                equipmentMaterial = equipment.type.name,
            )
        )

        if (response !is SelectionCubeCandidateResponse.Success) {
            sendSelectionFailure(player, response)
            return
        }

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

            plugin.potentialStore.writePendingSelection(equipment, response.pending)

            cubeRollEventPublisher.publish(
                response.logSnapshot.toEvent(
                    playerUuid = player.uniqueId,
                    playerName = player.name,
                )
            )

            event.inventory.setItem(layout.equipmentSlot, null)
            openSelectionResult(player, holder, equipment, response.pending)
        }
    }

    fun reopenSelectionResult(
        player: Player,
        holder: CubeGuiHolder,
        equipment: ItemStack
    ) {
        val pending = plugin.potentialStore.readPendingSelection(equipment) ?: run {
            InventoryReturn.giveOrStore(plugin, player, equipment)
            return
        }

        if (!isMatchingPending(pending, holder)) {
            InventoryReturn.giveOrStore(plugin, player, equipment)
            return
        }

        if (!plugin.isEnabled) {
            storePendingSelectionEquipment(player, equipment, pending)
            return
        }

        plugin.server.scheduler.runTask(plugin, Runnable {
            if (!player.isOnline) {
                storePendingSelectionEquipment(player, equipment, pending)
                return@Runnable
            }

            openSelectionResult(player, holder, equipment, pending)
        })
    }

    private fun storePendingSelectionEquipment(
        player: Player,
        equipment: ItemStack,
        pending: PendingCubeSelection,
    ) {
        plugin.potentialStore.writePotential(equipment, pending.oldPotential)
        plugin.potentialLoreRenderer.render(equipment, pending.oldPotential)
        plugin.itemRecoveryService.store(player.uniqueId, equipment)
    }

    private fun handleSelectionResultClick(
        event: InventoryClickEvent,
        holder: CubeGuiHolder,
        player: Player,
        equipment: ItemStack,
        pending: PendingCubeSelection,
        rawSlot: Int
    ) {
        if (rawSlot == layout.rerollSlot) {
            rerollSelectionCandidate(event.inventory, player, holder, equipment, pending)
            return
        }

        val choice = when (rawSlot) {
            layout.keepOldSlot -> SelectionCubeChoice.KEEP_OLD
            layout.applyNewSlot -> SelectionCubeChoice.APPLY_NEW
            else -> return
        }

        val response = controller.select(
            SelectionCubeSelectCommand(
                cube = holder.cube,
                pending = pending,
                choice = choice,
                itemType = ItemTypeDetector.detect(equipment),
                equipmentMaterial = equipment.type.name,
            )
        )

        val success = when (response) {
            is SelectionCubeSelectResponse.Success -> response
        }

        plugin.potentialStore.writePotential(equipment, success.selectedPotential)
        plugin.potentialStore.clearPendingSelection(equipment)
        plugin.potentialLoreRenderer.render(equipment, success.selectedPotential)

        cubeRollEventPublisher.publish(
            success.logSnapshot.toEvent(
                playerUuid = player.uniqueId,
                playerName = player.name,
            )
        )

        holder.selectionEquipment = null
        event.inventory.setItem(layout.equipmentSlot, null)
        InventoryReturn.giveOrStore(plugin, player, equipment)

        player.closeInventory()
        when (choice) {
            SelectionCubeChoice.KEEP_OLD -> player.sendMessage("Kept the old potential.")
            SelectionCubeChoice.APPLY_NEW -> player.sendMessage("Applied the new potential.")
        }
    }

    private fun rerollSelectionCandidate(
        inventory: Inventory,
        player: Player,
        holder: CubeGuiHolder,
        equipment: ItemStack,
        pending: PendingCubeSelection
    ) {
        val response = controller.generateCandidate(
            SelectionCubeCandidateCommand(
                cube = holder.cube,
                basePotential = pending.oldPotential,
                itemType = ItemTypeDetector.detect(equipment),
                hasEnoughCubes = actionHelper.hasEnoughCubeInHand(
                    player = player,
                    hand = holder.hand,
                    amount = holder.cube.consume
                ),
                logEventType = CubeRollLogEventType.SELECTION_REROLL_CANDIDATE,
                equipmentMaterial = equipment.type.name,
            )
        )

        if (response !is SelectionCubeCandidateResponse.Success) {
            sendSelectionFailure(player, response)
            return
        }

        actionHelper.runRerollAnimation(
            player = player,
            holder = holder,
            inventory = inventory,
            gradeUp = response.gradeUp
        ) {
            if (!actionHelper.consumeCubeInHand(player, holder.hand, response.consumeAmount)) {
                player.sendMessage("Not enough cubes.")
                return@runRerollAnimation
            }

            plugin.potentialStore.writePendingSelection(equipment, response.pending)

            cubeRollEventPublisher.publish(
                response.logSnapshot.toEvent(
                    playerUuid = player.uniqueId,
                    playerName = player.name,
                )
            )

            holder.selectionEquipment = null
            openSelectionResult(player, holder, equipment, response.pending)
            player.sendMessage("Selection cube candidate has been rerolled.")
        }
    }

    private fun openSelectionResult(
        player: Player,
        holder: CubeGuiHolder,
        equipment: ItemStack,
        pending: PendingCubeSelection
    ) {
        val oldPreview = equipment.clone()
        val newPreview = equipment.clone()

        plugin.potentialLoreRenderer.render(oldPreview, pending.oldPotential)
        plugin.potentialLoreRenderer.render(newPreview, pending.newPotential)

        SelectionCubeGui.showSelection(
            player = player,
            cube = holder.cube,
            hand = holder.hand,
            pending = pending,
            equipment = equipment,
            oldPreview = oldPreview,
            newPreview = newPreview,
            rerollButton = plugin.guiItemRegistry.rerollButton(),
            layout = layout
        )
    }

    private fun schedulePendingSelectionResume(
        event: InventoryClickEvent,
        holder: CubeGuiHolder
    ) {
        val player = event.whoClicked as? Player ?: return
        val inventory = event.inventory

        plugin.server.scheduler.runTask(plugin, Runnable {
            if (!player.isOnline || !plugin.isEnabled) {
                return@Runnable
            }

            val equipment = inventory.getItem(layout.equipmentSlot)
            if (equipment == null || equipment.type.isAir) {
                return@Runnable
            }

            val pending = plugin.potentialStore.readPendingSelection(equipment) ?: return@Runnable
            if (!isMatchingPending(pending, holder)) {
                player.sendMessage("Resolve the pending cube result first.")
                return@Runnable
            }

            inventory.setItem(layout.equipmentSlot, null)
            openSelectionResult(player, holder, equipment, pending)
        })
    }

    private fun isMatchingPending(
        pending: PendingCubeSelection,
        holder: CubeGuiHolder
    ): Boolean {
        return pending.cubeId == holder.cube.id &&
                pending.cubeBehavior == holder.cube.behavior.name
    }
}

private fun sendSelectionFailure(
    player: Player,
    response: SelectionCubeCandidateResponse
) {
    when (response) {
        SelectionCubeCandidateResponse.NoPotential -> {
            player.sendMessage("This equipment has no potential yet.")
            return
        }

        SelectionCubeCandidateResponse.CubeCannotUseOnGrade -> {
            player.sendMessage("This cube cannot be used on that grade.")
            return
        }

        SelectionCubeCandidateResponse.UnsupportedItemType -> {
            player.sendMessage("This item type cannot use potentials yet.")
            return
        }

        SelectionCubeCandidateResponse.NotEnoughCubes -> {
            player.sendMessage("Not enough cubes.")
            return
        }

        SelectionCubeCandidateResponse.NoAvailableOptions -> {
            player.sendMessage("No available potential options.")
            return
        }

        is SelectionCubeCandidateResponse.Success -> Unit
    }
}
