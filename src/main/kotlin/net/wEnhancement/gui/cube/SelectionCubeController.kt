package net.wEnhancement.gui.cube

import net.wEnhancement.WEnhancement
import net.wEnhancement.gui.CubeActionHelper
import net.wEnhancement.gui.CubeGuiHolder
import net.wEnhancement.gui.InventoryReturn
import net.wEnhancement.logging.CubeRollLogEvent
import net.wEnhancement.logging.CubeRollLogEventType
import net.wEnhancement.options.ItemTypeDetector
import net.wEnhancement.potential.PendingCubeSelection
import org.bukkit.entity.Player
import org.bukkit.event.inventory.InventoryClickEvent
import org.bukkit.inventory.Inventory
import org.bukkit.inventory.ItemStack

class SelectionCubeController(
    private val plugin: WEnhancement,
    private val actionHelper: CubeActionHelper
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

        if (!holder.cube.canUseOnGrade(currentPotential.grade)) {
            player.sendMessage("This cube cannot be used on that grade.")
            return
        }

        val itemType = ItemTypeDetector.detect(equipment)
        if (itemType == null) {
            player.sendMessage("This item type cannot use potentials yet.")
            return
        }

        val finalGrade = plugin.cubeRegistry.rollFinalGrade(
            cube = holder.cube,
            currentGrade = currentPotential.grade
        )

        val newPotential = plugin.potentialRoller.roll(
            grade = finalGrade,
            itemType = itemType,
            lineCount = currentPotential.lines.size,
            allowDuplicateOptions = true
        )

        if (newPotential == null) {
            player.sendMessage("No available potential options.")
            return
        }

        if (!actionHelper.hasEnoughCubeInHand(player, holder.hand, holder.cube.consume)) {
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

            val pendingSelection = PendingCubeSelection(
                cubeId = holder.cube.id,
                cubeBehavior = holder.cube.behavior.name,
                oldPotential = currentPotential,
                newPotential = newPotential
            )

            plugin.potentialStore.writePendingSelection(equipment, pendingSelection)
            plugin.cubeRollLogService.enqueue(
                CubeRollLogEvent(
                    playerUuid = player.uniqueId,
                    playerName = player.name,
                    eventType = CubeRollLogEventType.SELECTION_GENERATED,
                    cubeId = holder.cube.id,
                    cubeBehavior = holder.cube.behavior.name,
                    itemType = itemType.name,
                    equipmentMaterial = equipment.type.name,
                    beforePotential = currentPotential,
                    candidatePotential = newPotential,
                    consumeAmount = holder.cube.consume
                )
            )

            event.inventory.setItem(layout.equipmentSlot, null)
            openSelectionResult(player, holder, equipment, pendingSelection)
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

        if(!isMatchingPending(pending, holder)) {
            InventoryReturn.giveOrStore(plugin, player, equipment)
            return
        }

        if(!plugin.isEnabled) {
            storePendingSelectionEquipment(player, equipment, pending)
            return
        }

        plugin.server.scheduler.runTask(plugin, Runnable{
            if(!player.isOnline) {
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

        val selectedPotential = when (rawSlot) {
            layout.keepOldSlot -> pending.oldPotential
            layout.applyNewSlot -> pending.newPotential
            else -> return
        }

        val logEventType = when (rawSlot) {
            layout.keepOldSlot -> CubeRollLogEventType.SELECTION_KEEP_OLD
            layout.applyNewSlot -> CubeRollLogEventType.SELECTION_APPLY_NEW
            else -> return
        }

        plugin.potentialStore.writePotential(equipment, selectedPotential)
        plugin.potentialStore.clearPendingSelection(equipment)
        plugin.potentialLoreRenderer.render(equipment, selectedPotential)
        plugin.cubeRollLogService.enqueue(
            CubeRollLogEvent(
                playerUuid = player.uniqueId,
                playerName = player.name,
                eventType = logEventType,
                cubeId = holder.cube.id,
                cubeBehavior = holder.cube.behavior.name,
                itemType = ItemTypeDetector.detect(equipment)?.name,
                equipmentMaterial = equipment.type.name,
                beforePotential = pending.oldPotential,
                candidatePotential = pending.newPotential,
                afterPotential = selectedPotential
            )
        )

        holder.selectionEquipment = null
        event.inventory.setItem(layout.equipmentSlot, null)
        InventoryReturn.giveOrStore(plugin, player, equipment)

        player.closeInventory()
        if (rawSlot == layout.keepOldSlot) {
            player.sendMessage("Kept the old potential.")
        } else {
            player.sendMessage("Applied the new potential.")
        }
    }

    private fun rerollSelectionCandidate(
        inventory: Inventory,
        player: Player,
        holder: CubeGuiHolder,
        equipment: ItemStack,
        pending: PendingCubeSelection
    ) {
        if (!holder.cube.canUseOnGrade(pending.oldPotential.grade)) {
            player.sendMessage("This cube cannot be used on that grade.")
            return
        }

        val itemType = ItemTypeDetector.detect(equipment)
        if (itemType == null) {
            player.sendMessage("This item type cannot use potentials yet.")
            return
        }

        val finalGrade = plugin.cubeRegistry.rollFinalGrade(
            cube = holder.cube,
            currentGrade = pending.oldPotential.grade
        )

        val newPotential = plugin.potentialRoller.roll(
            grade = finalGrade,
            itemType = itemType,
            lineCount = pending.oldPotential.lines.size,
            allowDuplicateOptions = true
        )

        if (newPotential == null) {
            player.sendMessage("No available potential options.")
            return
        }

        if (!actionHelper.hasEnoughCubeInHand(player, holder.hand, holder.cube.consume)) {
            player.sendMessage("Not enough cubes.")
            return
        }

        actionHelper.runRerollAnimation(
            player = player,
            holder = holder,
            inventory = inventory,
            gradeUp = finalGrade != pending.oldPotential.grade
        ) {
            if(!actionHelper.consumeCubeInHand(player, holder.hand, holder.cube.consume)) {
                player.sendMessage("Not enough cubes.")
                return@runRerollAnimation
            }

            val newPending = PendingCubeSelection(
                cubeId = holder.cube.id,
                cubeBehavior = holder.cube.behavior.name,
                oldPotential = pending.oldPotential,
                newPotential = newPotential,
            )

            plugin.potentialStore.writePendingSelection(equipment, newPending)
            plugin.cubeRollLogService.enqueue(
                CubeRollLogEvent(
                    playerUuid = player.uniqueId,
                    playerName = player.name,
                    eventType = CubeRollLogEventType.SELECTION_REROLL_CANDIDATE,
                    cubeId = holder.cube.id,
                    cubeBehavior = holder.cube.behavior.name,
                    itemType = itemType.name,
                    equipmentMaterial = equipment.type.name,
                    beforePotential = pending.oldPotential,
                    candidatePotential = newPotential,
                    consumeAmount = holder.cube.consume
                )
            )

            holder.selectionEquipment = null
            openSelectionResult(player, holder, equipment, newPending)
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