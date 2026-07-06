package net.wEnhancement.gui

import net.wEnhancement.WEnhancement
import net.wEnhancement.gui.cube.SelectionCubeGui
import net.wEnhancement.gui.cube.RerollCubeGui
import net.wEnhancement.gui.cube.LockingCubeGui
import net.wEnhancement.options.ItemTypeDetector
import net.wEnhancement.potential.PendingCubeSelection
import net.wEnhancement.potential.RolledPotential
import org.bukkit.Material
import org.bukkit.entity.Player
import org.bukkit.event.EventHandler
import org.bukkit.event.Listener
import org.bukkit.event.inventory.InventoryClickEvent
import org.bukkit.event.inventory.InventoryCloseEvent
import org.bukkit.event.inventory.InventoryDragEvent
import org.bukkit.inventory.EquipmentSlot
import org.bukkit.inventory.Inventory
import org.bukkit.inventory.ItemStack
import java.util.UUID

class CubeGuiListener(
    private val plugin: WEnhancement
) : Listener {
    private val rerollCooldownUntil = mutableMapOf<UUID, Long>()

    private val rerollLayout
        get() = plugin.guiLayoutRegistry.rerollCube

    private val selectionLayout
        get() = plugin.guiLayoutRegistry.selectionCube

    private val lockingLayout
        get() = plugin.guiLayoutRegistry.lockingCube

    @EventHandler
    fun onInventoryClick(event: InventoryClickEvent) {
        val holder = event.inventory.holder as? CubeGuiHolder ?: return
        val rawSlot = event.rawSlot

        if (holder.animating) {
            event.isCancelled = true
            return
        }

        if (rawSlot < 0) {
            event.isCancelled = true
            return
        }

        if (rawSlot >= event.inventory.size) {
            event.isCancelled = event.isShiftClick
            return
        }

        when (holder.type) {
            CubeGuiType.REROLL -> handleRerollClick(event, holder, rawSlot)
            CubeGuiType.SELECTION -> handleBlackClick(event, holder, rawSlot)
            CubeGuiType.LOCKING -> handleWhiteClick(event, holder, rawSlot)
        }
    }

    @EventHandler
    fun onInventoryDrag(event: InventoryDragEvent) {
        val holder = event.inventory.holder as? CubeGuiHolder ?: return
        if (holder.animating) {
            event.isCancelled = true
            return
        }

        val touchesTopInventory = event.rawSlots.any { slot ->
            slot >= 0 && slot < event.inventory.size
        }

        if (touchesTopInventory) {
            event.isCancelled = true
        }
    }

    private fun handleRerollClick(
        event: InventoryClickEvent,
        holder: CubeGuiHolder,
        rawSlot: Int
    ) {
        val layout = rerollLayout
        if (rawSlot == layout.equipmentSlot) {
            return
        }

        event.isCancelled = true

        if (rawSlot != layout.rerollSlot) {
            return
        }

        val player = event.whoClicked as? Player ?: return
        val equipment = event.inventory.getItem(layout.equipmentSlot)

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

        if (!hasEnoughCubeInHand(player, holder.hand, holder.cube.consume)) {
            player.sendMessage("Not enough cubes.")
            return
        }

        runRerollAnimation(
            player = player,
            holder = holder,
            inventory = event.inventory,
            gradeUp = finalGrade != currentPotential.grade
        ) {
            val layout = rerollLayout
            if (!consumeCubeInHand(player, holder.hand, holder.cube.consume)) {
                player.sendMessage("Not enough cubes.")
                return@runRerollAnimation
            }

            plugin.potentialStore.writePotential(equipment, newPotential)
            plugin.potentialLoreRenderer.render(equipment, newPotential)

            event.inventory.setItem(rerollLayout.equipmentSlot, equipment)
            player.sendMessage("Potential has been rerolled.")
        }
    }

    private fun handleBlackClick(
        event: InventoryClickEvent,
        holder: CubeGuiHolder,
        rawSlot: Int
    ) {
        val layout = selectionLayout
        if (holder.pendingSelection == null && rawSlot == layout.equipmentSlot) {
            schedulePendingSelectionResume(event, holder)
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

        if (!hasEnoughCubeInHand(player, holder.hand, holder.cube.consume)) {
            player.sendMessage("Not enough cubes.")
            return
        }

        runRerollAnimation(
            player = player,
            holder = holder,
            inventory = event.inventory,
            gradeUp = finalGrade != currentPotential.grade
        ) {
            if (!consumeCubeInHand(player, holder.hand, holder.cube.consume)) {
                player.sendMessage("Not enough cubes.")
                return@runRerollAnimation
            }

            val pendingSelection = PendingCubeSelection(
                cubeId = holder.cube.id,
                cubeBehavior = holder.cube.behavior.name,
                oldPotential = currentPotential,
                newPotential = newPotential,
            )

            plugin.potentialStore.writePendingSelection(equipment, pendingSelection)
            event.inventory.setItem(layout.equipmentSlot, null)
            openBlackSelection(player, holder, equipment, pendingSelection)
        }
    }

    private fun handleBlackSelectionClick(
        event: InventoryClickEvent,
        holder: CubeGuiHolder,
        player: Player,
        equipment: ItemStack,
        pending: PendingCubeSelection,
        rawSlot: Int
    ) {
        val layout = selectionLayout
        if (rawSlot == layout.rerollSlot) {
            rerollBlackSelection(event.inventory, player, holder, equipment, pending)
            return
        }

        val selectedPotential = when (rawSlot) {
            layout.oldSlot -> pending.oldPotential
            layout.newSlot -> pending.newPotential
            else -> return
        }

        plugin.potentialStore.writePotential(equipment, selectedPotential)
        plugin.potentialStore.clearPendingSelection(equipment)
        plugin.potentialLoreRenderer.render(equipment, selectedPotential)

        holder.blackSelectionEquipment = null
        event.inventory.setItem(layout.equipmentSlot, null)
        InventoryReturn.giveOrStore(plugin, player, equipment)

        player.closeInventory()
        if (rawSlot == layout.keepOldSlot) {
            player.sendMessage("Kept the old potential.")
        } else {
            player.sendMessage("Applied the new potential.")
        }
    }

    private fun rerollBlackSelection(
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

        if (!hasEnoughCubeInHand(player, holder.hand, holder.cube.consume)) {
            player.sendMessage("Not enough cubes.")
            return
        }

        runRerollAnimation(
            player = player,
            holder = holder,
            inventory = inventory,
            gradeUp = finalGrade != pending.oldPotential.grade
        ) {
            if (!consumeCubeInHand(player, holder.hand, holder.cube.consume)) {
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
            holder.blackSelectionEquipment = null
            openBlackSelection(player, holder, equipment, newPending)
            player.sendMessage("Black cube result has been rerolled.")
        }
    }

    private fun openBlackSelection(
        player: Player,
        holder: CubeGuiHolder,
        equipment: ItemStack,
        pending: PendingCubeSelection
    ) {
        val layout = selectionLayout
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
        val layout = selectionLayout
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
            openBlackSelection(player, holder, equipment, pending)
        })
    }

    private fun handleWhiteClick(
        event: InventoryClickEvent,
        holder: CubeGuiHolder,
        rawSlot: Int
    ) {
        val layout = lockingLayout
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

        if (plugin.potentialStore.hasPendingSelection(equipment)) {
            player.sendMessage("Resolve the pending cube result first.")
            return
        }

        val currentPotential = plugin.potentialStore.readPotential(equipment)
        if (currentPotential == null) {
            player.sendMessage("This equipment has no potential yet.")
            return
        }

        val clickedLineIndex = layout.lockSlots[rawSlot]
        if (clickedLineIndex != null) {
            handleWhiteLockClick(event, holder, currentPotential, clickedLineIndex, player)
            return
        }

        if (rawSlot != layout.rerollSlot) {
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
        if (!hasEnoughCubeInHand(player, holder.hand, consumeAmount)) {
            player.sendMessage("Not enough cubes.")
            return
        }

        runRerollAnimation(
            player = player,
            holder = holder,
            inventory = event.inventory,
            gradeUp = finalGrade != currentPotential.grade
        ) {
            if (!consumeCubeInHand(player, holder.hand, consumeAmount)) {
                player.sendMessage("Not enough cubes.")
                return@runRerollAnimation
            }

            plugin.potentialStore.writePotential(equipment, newPotential)
            plugin.potentialLoreRenderer.render(equipment, newPotential)

            event.inventory.setItem(layout.equipmentSlot, null)
            InventoryReturn.giveOrStore(plugin, player, equipment)

            player.closeInventory()
            player.sendMessage("Unlocked potential lines have been rerolled.")
        }
    }

    private fun handleWhiteLockClick(
        event: InventoryClickEvent,
        holder: CubeGuiHolder,
        currentPotential: RolledPotential,
        lineIndex: Int,
        player: Player
    ) {
        val layout = lockingLayout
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
        LockingCubeGui.updateLockButtons(event.inventory, layout, currentPotential, holder.lockedLineIndexes)
    }
    private fun isMatchingPending(
        pending: PendingCubeSelection,
        holder: CubeGuiHolder
    ): Boolean {
        return pending.cubeId == holder.cube.id &&
            pending.cubeBehavior == holder.cube.behavior.name
    }

    private fun runRerollAnimation(
        player: Player,
        holder: CubeGuiHolder,
        inventory: Inventory,
        gradeUp: Boolean,
        onComplete: () -> Unit
    ) {
        if (!tryStartRerollCooldown(player)) {
            return
        }

        plugin.guiAnimationService.play(
            player = player,
            holder = holder,
            inventory = inventory,
            animation = plugin.guiAnimationRegistry.animation(gradeUp),
            onComplete = onComplete
        )
    }

    private fun tryStartRerollCooldown(player: Player): Boolean {
        val cooldownTicks = plugin.guiAnimationRegistry.cooldownTicks()
        if (cooldownTicks <= 0) {
            return true
        }

        val now = System.currentTimeMillis()
        val availableAt = rerollCooldownUntil[player.uniqueId] ?: 0L
        if (now < availableAt) {
            val remaining = ((availableAt - now) / 50L).coerceAtLeast(1L)
            player.sendMessage("Please wait ${remaining} tick(s) before rerolling again.")
            return false
        }

        rerollCooldownUntil[player.uniqueId] = now + cooldownTicks * 50L
        return true
    }

    private fun hasEnoughCubeInHand(
        player: Player,
        hand: EquipmentSlot,
        amount: Int
    ): Boolean {
        val item = when (hand) {
            EquipmentSlot.HAND -> player.inventory.itemInMainHand
            EquipmentSlot.OFF_HAND -> player.inventory.itemInOffHand
            else -> return false
        }

        return plugin.cubeItemService.isCubeItem(item) && item.amount >= amount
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
        val rerollLayout = rerollLayout
        val selectionLayout = selectionLayout
        val lockingLayout = lockingLayout
        val holder = event.inventory.holder as? CubeGuiHolder ?: return
        val player = event.player as? Player ?: return
        if (holder.animating) {
            plugin.guiAnimationService.restore(event.inventory, holder.animationOriginalItems)
            holder.animating = false
            holder.animationOriginalItems = emptyMap()
        }

        val equipmentSlot = when (holder.type) {
            CubeGuiType.REROLL -> rerollLayout.equipmentSlot
            CubeGuiType.SELECTION -> selectionLayout.equipmentSlot
            CubeGuiType.LOCKING -> lockingLayout.equipmentSlot
        }
        val item = if (holder.type == CubeGuiType.SELECTION && holder.pendingSelection != null) {
            holder.blackSelectionEquipment
        } else {
            event.inventory.getItem(equipmentSlot)
        }

        if (holder.type == CubeGuiType.SELECTION && holder.pendingSelection != null && item != null && !item.type.isAir) {
            holder.blackSelectionEquipment = null
            event.inventory.setItem(equipmentSlot, null)
            reopenBlackSelection(player, holder, item)
            return
        }

        InventoryReturn.giveOrStore(plugin, player, item)
        event.inventory.setItem(equipmentSlot, null)
    }

    private fun reopenBlackSelection(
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

            openBlackSelection(player, holder, equipment, pending)
        })
    }

    private fun storePendingSelectionEquipment(
        player: Player,
        equipment: ItemStack,
        pending: PendingCubeSelection
    ) {
        plugin.potentialStore.writePotential(equipment, pending.oldPotential)
        plugin.potentialLoreRenderer.render(equipment, pending.oldPotential)
        plugin.itemRecoveryService.store(player.uniqueId, equipment)
    }
}
