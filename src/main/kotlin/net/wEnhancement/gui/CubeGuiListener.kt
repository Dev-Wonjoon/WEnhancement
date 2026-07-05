package net.wEnhancement.gui

import net.wEnhancement.WEnhancement
import net.wEnhancement.options.ItemTypeDetector
import net.wEnhancement.potential.PendingCubeSelection
import org.bukkit.Material
import org.bukkit.entity.Player
import org.bukkit.event.EventHandler
import org.bukkit.event.Listener
import org.bukkit.event.inventory.InventoryClickEvent
import org.bukkit.event.inventory.InventoryCloseEvent
import org.bukkit.event.inventory.InventoryDragEvent
import org.bukkit.inventory.EquipmentSlot
import org.bukkit.inventory.ItemStack

class CubeGuiListener(
    private val plugin: WEnhancement
) : Listener {

    @EventHandler
    fun onInventoryClick(event: InventoryClickEvent) {
        val holder = event.inventory.holder as? CubeGuiHolder ?: return
        val rawSlot = event.rawSlot

        if (rawSlot < 0) {
            event.isCancelled = true
            return
        }

        if (rawSlot >= event.inventory.size) {
            event.isCancelled = event.isShiftClick
            return
        }

        when (holder.type) {
            CubeGuiType.RED -> handleRedClick(event, holder, rawSlot)
            CubeGuiType.BLACK -> handleBlackClick(event, holder, rawSlot)
            CubeGuiType.WHITE -> handleWhiteClick(event, holder, rawSlot)
        }
    }

    @EventHandler
    fun onInventoryDrag(event: InventoryDragEvent) {
        val holder = event.inventory.holder as? CubeGuiHolder ?: return
        val touchesTopInventory = event.rawSlots.any { slot ->
            slot >= 0 && slot < event.inventory.size
        }

        if (touchesTopInventory) {
            event.isCancelled = true
        }
    }

    private fun handleRedClick(
        event: InventoryClickEvent,
        holder: CubeGuiHolder,
        rawSlot: Int
    ) {
        if (rawSlot == RedCubeGui.EQUIPMENT_SLOT) {
            return
        }

        event.isCancelled = true

        if (rawSlot != RedCubeGui.REROLL_SLOT) {
            return
        }

        val player = event.whoClicked as? Player ?: return
        val equipment = event.inventory.getItem(RedCubeGui.EQUIPMENT_SLOT)

        if (equipment == null || equipment.type.isAir) {
            player.sendMessage("Put equipment in the slot.")
            return
        }

        if (plugin.potentialStore.hasPendingSelection(equipment)) {
            player.sendMessage("Resolve the pending cube result first.")
            return
        }

        val currentPotential = plugin.potentialStore.readPotential(equipment)
        if (currentPotential == null) {
            player.sendMessage("This equipment has no potential yet.")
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

        if (!consumeCubeInHand(player, holder.hand, holder.cube.consume)) {
            player.sendMessage("Not enough cubes.")
            return
        }

        plugin.potentialStore.writePotential(equipment, newPotential)
        plugin.potentialLoreRenderer.render(equipment, newPotential)

        event.inventory.setItem(RedCubeGui.EQUIPMENT_SLOT, equipment)
        player.sendMessage("Potential has been rerolled.")
    }

    private fun handleBlackClick(
        event: InventoryClickEvent,
        holder: CubeGuiHolder,
        rawSlot: Int
    ) {
        if (holder.pendingSelection == null && rawSlot == BlackCubeGui.EQUIPMENT_SLOT) {
            return
        }

        event.isCancelled = true

        val player = event.whoClicked as? Player ?: return
        val pending = holder.pendingSelection
        if (pending != null) {
            val equipment = holder.blackSelectionEquipment
            if (equipment == null || equipment.type.isAir) {
                player.closeInventory()
                return
            }

            handleBlackSelectionClick(event, holder, player, equipment, pending, rawSlot)
            return
        }

        val equipment = event.inventory.getItem(BlackCubeGui.EQUIPMENT_SLOT)

        if (equipment == null || equipment.type.isAir) {
            player.sendMessage("Put equipment in the slot.")
            return
        }

        if (rawSlot != BlackCubeGui.REROLL_SLOT) {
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

            event.inventory.setItem(BlackCubeGui.EQUIPMENT_SLOT, null)
            openBlackSelection(player, holder, equipment, existingPending)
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

        if (!consumeCubeInHand(player, holder.hand, holder.cube.consume)) {
            player.sendMessage("Not enough cubes.")
            return
        }

        val pendingSelection = PendingCubeSelection(
            cubeId = holder.cube.id,
            cubeBehavior = holder.cube.behavior.name,
            oldPotential = currentPotential,
            newPotential = newPotential,
        )

        plugin.potentialStore.writePendingSelection(equipment, pendingSelection)
        event.inventory.setItem(BlackCubeGui.EQUIPMENT_SLOT, null)
        openBlackSelection(player, holder, equipment, pendingSelection)
    }

    private fun handleBlackSelectionClick(
        event: InventoryClickEvent,
        holder: CubeGuiHolder,
        player: Player,
        equipment: ItemStack,
        pending: PendingCubeSelection,
        rawSlot: Int
    ) {
        if (rawSlot == BlackCubeGui.REROLL_SLOT) {
            rerollBlackSelection(player, holder, equipment, pending)
            return
        }

        val selectedPotential = when (rawSlot) {
            BlackCubeGui.KEEP_OLD_SLOT -> pending.oldPotential
            BlackCubeGui.APPLY_NEW_SLOT -> pending.newPotential
            else -> return
        }

        plugin.potentialStore.writePotential(equipment, selectedPotential)
        plugin.potentialStore.clearPendingSelection(equipment)
        plugin.potentialLoreRenderer.render(equipment, selectedPotential)

        holder.blackSelectionEquipment = null
        event.inventory.setItem(BlackCubeGui.EQUIPMENT_SLOT, null)
        InventoryReturn.giveOrDrop(player, equipment)

        player.closeInventory()
        if (rawSlot == BlackCubeGui.KEEP_OLD_SLOT) {
            player.sendMessage("Kept the old potential.")
        } else {
            player.sendMessage("Applied the new potential.")
        }
    }

    private fun rerollBlackSelection(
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

        if (!consumeCubeInHand(player, holder.hand, holder.cube.consume)) {
            player.sendMessage("Not enough cubes.")
            return
        }

        val newPending = PendingCubeSelection(
            cubeId = holder.cube.id,
            cubeBehavior = holder.cube.behavior.name,
            oldPotential = pending.oldPotential,
            newPotential = newPotential,
        )

        plugin.potentialStore.writePendingSelection(equipment, newPending)
        holder.blackSelectionEquipment = null
        openBlackSelection(player, holder, equipment, newPending)
        player.sendMessage("Black cube result has been rerolled.")
    }

    private fun openBlackSelection(
        player: Player,
        holder: CubeGuiHolder,
        equipment: ItemStack,
        pending: PendingCubeSelection
    ) {
        val oldPreview = equipment.clone()
        val newPreview = equipment.clone()

        plugin.potentialLoreRenderer.render(oldPreview, pending.oldPotential)
        plugin.potentialLoreRenderer.render(newPreview, pending.newPotential)

        BlackCubeGui.showSelection(
            player = player,
            cube = holder.cube,
            hand = holder.hand,
            pending = pending,
            equipment = equipment,
            oldPreview = oldPreview,
            newPreview = newPreview,
            rerollButton = plugin.guiItemRegistry.rerollButton()
        )
    }

    private fun handleWhiteClick(
        event: InventoryClickEvent,
        holder: CubeGuiHolder,
        rawSlot: Int
    ) {
        if (rawSlot == WhiteCubeGui.EQUIPMENT_SLOT) {
            return
        }

        event.isCancelled = true

        val player = event.whoClicked as? Player ?: return
        val equipment = event.inventory.getItem(WhiteCubeGui.EQUIPMENT_SLOT)

        if (equipment == null || equipment.type.isAir) {
            player.sendMessage("Put equipment in the slot.")
            return
        }

        if (plugin.potentialStore.hasPendingSelection(equipment)) {
            player.sendMessage("Resolve the pending cube result first.")
            return
        }

        val currentPotential = plugin.potentialStore.readPotential(equipment)
        if (currentPotential == null) {
            player.sendMessage("This equipment has no potential yet.")
            return
        }

        val clickedLineIndex = WhiteCubeGui.lineIndexForSlot(rawSlot)
        if (clickedLineIndex != null) {
            handleWhiteLockClick(event, holder, currentPotential, clickedLineIndex, player)
            return
        }

        if (rawSlot != WhiteCubeGui.REROLL_SLOT) {
            return
        }

        if (!holder.cube.canUseOnGrade(currentPotential.grade)) {
            player.sendMessage("This cube cannot be used on that grade.")
            return
        }

        val lockedLineIndexes = holder.lockedLineIndexes
            .filter { index -> index in currentPotential.lines.indices }
            .toSet()

        if (lockedLineIndexes.size >= currentPotential.lines.size) {
            player.sendMessage("At least one line must remain unlocked.")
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

        val basePotential = currentPotential.copy(grade = finalGrade)
        val newPotential = plugin.potentialRoller.rerollUnlockedLines(
            current = basePotential,
            itemType = itemType,
            lockedLineIndexes = lockedLineIndexes,
            allowDuplicateOptions = true
        )

        if (newPotential == null) {
            player.sendMessage("No available potential options.")
            return
        }

        val consumeAmount = holder.cube.getWhiteCubeConsumeAmount(lockedLineIndexes.size)
        if (!consumeCubeInHand(player, holder.hand, consumeAmount)) {
            player.sendMessage("Not enough cubes.")
            return
        }

        plugin.potentialStore.writePotential(equipment, newPotential)
        plugin.potentialLoreRenderer.render(equipment, newPotential)

        event.inventory.setItem(WhiteCubeGui.EQUIPMENT_SLOT, null)
        InventoryReturn.giveOrDrop(player, equipment)

        player.closeInventory()
        player.sendMessage("Unlocked potential lines have been rerolled.")
    }

    private fun handleWhiteLockClick(
        event: InventoryClickEvent,
        holder: CubeGuiHolder,
        currentPotential: net.wEnhancement.potential.RolledPotential,
        lineIndex: Int,
        player: Player
    ) {
        if (lineIndex !in currentPotential.lines.indices) {
            return
        }

        val lockedLineIndexes = holder.lockedLineIndexes.toMutableSet()
        if (lineIndex in lockedLineIndexes) {
            lockedLineIndexes -= lineIndex
        } else {
            if (lockedLineIndexes.size >= holder.cube.maxLockedLines) {
                player.sendMessage("No more lines can be locked.")
                return
            }

            lockedLineIndexes += lineIndex
        }

        holder.lockedLineIndexes = lockedLineIndexes
        WhiteCubeGui.updateLockButtons(event.inventory, currentPotential, holder.lockedLineIndexes)
    }
    private fun isMatchingPending(
        pending: PendingCubeSelection,
        holder: CubeGuiHolder
    ): Boolean {
        return pending.cubeId == holder.cube.id &&
            pending.cubeBehavior == holder.cube.behavior.name
    }

    private fun consumeCubeInHand(
        player: Player,
        hand: EquipmentSlot,
        amount: Int
    ): Boolean {
        val item = when (hand) {
            EquipmentSlot.HAND -> player.inventory.itemInMainHand
            EquipmentSlot.OFF_HAND -> player.inventory.itemInOffHand
            else -> return false
        }

        if (!plugin.cubeItemService.isCubeItem(item)) {
            return false
        }

        if (item.amount < amount) {
            return false
        }

        val newAmount = item.amount - amount
        val replacement = if (newAmount <= 0) {
            ItemStack(Material.AIR)
        } else {
            item.also { it.amount = newAmount }
        }

        when (hand) {
            EquipmentSlot.HAND -> player.inventory.setItemInMainHand(replacement)
            EquipmentSlot.OFF_HAND -> player.inventory.setItemInOffHand(replacement)
        }

        return true
    }

    @EventHandler
    fun onInventoryClose(event: InventoryCloseEvent) {
        val holder = event.inventory.holder as? CubeGuiHolder ?: return
        val player = event.player as? Player ?: return

        val equipmentSlot = when (holder.type) {
            CubeGuiType.RED -> RedCubeGui.EQUIPMENT_SLOT
            CubeGuiType.BLACK -> BlackCubeGui.EQUIPMENT_SLOT
            CubeGuiType.WHITE -> WhiteCubeGui.EQUIPMENT_SLOT
        }
        val item = if (holder.type == CubeGuiType.BLACK && holder.pendingSelection != null) {
            holder.blackSelectionEquipment
        } else {
            event.inventory.getItem(equipmentSlot)
        }

        if (holder.type == CubeGuiType.BLACK && holder.pendingSelection != null && item != null && !item.type.isAir) {
            holder.blackSelectionEquipment = null
            event.inventory.setItem(equipmentSlot, null)
            reopenBlackSelection(player, holder, item)
            return
        }

        InventoryReturn.giveOrDrop(player, item)
        event.inventory.setItem(equipmentSlot, null)
    }

    private fun reopenBlackSelection(
        player: Player,
        holder: CubeGuiHolder,
        equipment: ItemStack
    ) {
        val pending = plugin.potentialStore.readPendingSelection(equipment) ?: run {
            InventoryReturn.giveOrDrop(player, equipment)
            return
        }

        if (!isMatchingPending(pending, holder) || !plugin.isEnabled) {
            InventoryReturn.giveOrDrop(player, equipment)
            return
        }

        plugin.server.scheduler.runTask(plugin, Runnable {
            if (!player.isOnline) {
                InventoryReturn.giveOrDrop(player, equipment)
                return@Runnable
            }

            openBlackSelection(player, holder, equipment, pending)
        })
    }
}
