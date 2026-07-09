package net.wEnhancement.cube

import net.wEnhancement.WEnhancement
import net.wEnhancement.gui.CubeActionHelper
import net.wEnhancement.gui.CubeGuiHolder
import net.wEnhancement.gui.InventoryReturn
import net.wEnhancement.gui.cube.SelectionCubeGui
import net.wEnhancement.logging.CubeRollLogEventType
import net.wEnhancement.options.ItemTypeDetector
import net.wEnhancement.potential.PendingCubeSelection
import org.bukkit.entity.Player
import org.bukkit.event.inventory.InventoryClickEvent
import org.bukkit.inventory.Inventory
import org.bukkit.inventory.ItemStack

class SelectionCubeController(
    private val plugin: WEnhancement,
    private val actionHelper: CubeActionHelper,
    private val selectionActionService: SelectionCubeActionService
) {
    private val layout
        get() = plugin.guiLayoutRegistry.selectionCube

    fun handleClick(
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

        val result = selectionActionService.generateCandidate(
            SelectionCubeActionInput(
                cube = holder.cube,
                basePotential = currentPotential,
                itemType = ItemTypeDetector.detect(equipment),
                hasEnoughCubes = actionHelper.hasEnoughCubeInHand(
                    player = player,
                    hand = holder.hand,
                    amount = holder.cube.consume
                ),
                logEventType = CubeRollLogEventType.SELECTION_GENERATED,
                equipmentMaterial = equipment.type.name
            )
        )

        if (result !is SelectionCubeActionResult.Success) {
            sendSelectionActionFailure(player, result)
            return
        }

        actionHelper.runRerollAnimation(
            player = player,
            holder = holder,
            inventory = event.inventory,
            gradeUp = result.gradeUp,
        ) {
            if (!actionHelper.consumeCubeInHand(player, holder.hand, result.consumeAmount)) {
                player.sendMessage("Not enough cubes.")
                return@runRerollAnimation
            }

            plugin.potentialStore.writePendingSelection(equipment, result.pending)

            runCatching {
                plugin.cubeRollLogger.enqueue(
                    result.logSnapshot.toEvent(
                        playerUuid = player.uniqueId,
                        playerName = player.name,
                    )
                )
            }.onFailure { error ->
                plugin.logger.warning("Failed to enqueue cube roll log: ${error.message}")
            }

            event.inventory.setItem(layout.equipmentSlot, null)
            openSelectionResult(player, holder, equipment, result.pending)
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

        val result = selectionActionService.select(
            SelectionCubeSelectInput(
                cube = holder.cube,
                pending = pending,
                choice = choice,
                itemType = ItemTypeDetector.detect(equipment),
                equipmentMaterial = equipment.type.name,
            )
        )

        val success = when (result) {
            is SelectionCubeSelectResult.Success -> result
        }

        val selectedPotential = success.selectedPotential

        plugin.potentialStore.writePotential(equipment, selectedPotential)
        plugin.potentialStore.clearPendingSelection(equipment)
        plugin.potentialLoreRenderer.render(equipment, selectedPotential)

        runCatching {
            plugin.cubeRollLogger.enqueue(
                success.logSnapshot.toEvent(
                    playerUuid = player.uniqueId,
                    playerName = player.name,
                )
            )
        }.onFailure { error ->
            plugin.logger.warning("Failed to enqueue cube roll log: ${error.message}")
        }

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
        val result = selectionActionService.generateCandidate(
            SelectionCubeActionInput(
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

        if (result !is SelectionCubeActionResult.Success) {
            sendSelectionActionFailure(player, result)
            return
        }
        actionHelper.runRerollAnimation(
            player = player,
            holder = holder,
            inventory = inventory,
            gradeUp = result.gradeUp
        ) {
            if (!actionHelper.consumeCubeInHand(player, holder.hand, result.consumeAmount)) {
                player.sendMessage("Not enough cubes.")
                return@runRerollAnimation
            }

            plugin.potentialStore.writePendingSelection(equipment, result.pending)

            runCatching {
                plugin.cubeRollLogger.enqueue(
                    result.logSnapshot.toEvent(
                        playerUuid = player.uniqueId,
                        playerName = player.name,
                    )
                )
            }.onFailure { error ->
                plugin.logger.warning("Failed to enqueue cube roll log: ${error.message}")
            }

            holder.selectionEquipment = null
            openSelectionResult(player, holder, equipment, result.pending)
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

private fun sendSelectionActionFailure(
    player: Player,
    result: SelectionCubeActionResult
) {
    when (result) {
        SelectionCubeActionResult.NoPotential -> {
            player.sendMessage("This equipment has no potential yet.")
            return
        }

        SelectionCubeActionResult.CubeCannotUseOnGrade -> {
            player.sendMessage("This cube cannot be used on that grade.")
            return
        }

        SelectionCubeActionResult.UnsupportedItemType -> {
            player.sendMessage("This item type cannot use potentials yet.")
            return
        }

        SelectionCubeActionResult.NotEnoughCubes -> {
            player.sendMessage("Not enough cubes.")
            return
        }

        SelectionCubeActionResult.NoAvailableOptions -> {
            player.sendMessage("No available potential options.")
            return
        }

        is SelectionCubeActionResult.Success -> Unit
    }
}