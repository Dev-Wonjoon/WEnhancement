package net.wEnhancement

import net.wEnhancement.gui.CubeGuiHolder
import net.wEnhancement.cube.CubeItemService
import net.wEnhancement.cube.CubeRegistry
import net.wEnhancement.cube.RerollCubeActionService
import net.wEnhancement.gui.GuiAnimationRegistry
import net.wEnhancement.gui.GuiAnimationService
import net.wEnhancement.gui.CubeGuiType
import net.wEnhancement.gui.GuiItemRegistry
import net.wEnhancement.gui.GuiLayoutRegistry
import net.wEnhancement.gui.UnlockGui
import net.wEnhancement.gui.UnlockGuiHolder
import net.wEnhancement.lore.PotentialLoreRenderer
import net.wEnhancement.options.OptionRegistry
import net.wEnhancement.options.EcoStatSyncService
import net.wEnhancement.item.ItemRecoveryService
import net.wEnhancement.logging.CubeRollLogger
import net.wEnhancement.potential.EcoStatApplier
import net.wEnhancement.potential.PotentialPdcStore
import net.wEnhancement.potential.PotentialRefreshService
import net.wEnhancement.potential.PotentialRoller
import net.wEnhancement.unlock.UnlockItemService
import net.wEnhancement.unlock.UnlockRegistry
import org.bukkit.plugin.java.JavaPlugin

class WEnhancement : JavaPlugin() {
    lateinit var potentialStore: PotentialPdcStore
        private set

    lateinit var optionRegistry: OptionRegistry
        private set

    lateinit var ecoStatSyncService: EcoStatSyncService
        private set

    lateinit var potentialRoller: PotentialRoller
        private set

    lateinit var potentialRefreshService: PotentialRefreshService
        private set

    lateinit var ecoStatApplier: EcoStatApplier
        private set

    lateinit var cubeRegistry: CubeRegistry
        private set

    lateinit var cubeItemService: CubeItemService
        private set

    lateinit var itemRecoveryService: ItemRecoveryService
        private set

    lateinit var potentialLoreRenderer: PotentialLoreRenderer

    lateinit var unlockRegistry: UnlockRegistry
        private set

    lateinit var unlockItemService: UnlockItemService
        private set

    lateinit var unlockGui: UnlockGui
        private set

    lateinit var guiItemRegistry: GuiItemRegistry
        private set

    lateinit var guiLayoutRegistry: GuiLayoutRegistry
        private set

    lateinit var guiAnimationRegistry: GuiAnimationRegistry
        private set

    lateinit var guiAnimationService: GuiAnimationService
        private set

    lateinit var cubeRollLogger: CubeRollLogger
        private set

    lateinit var rerollCubeActionService: RerollCubeActionService
        private set

    override fun onEnable() {
        saveDefaultConfig()

        val components = WEnhancementCompositionRoot(this).build()
        installComponents(components)

        server.pluginManager.registerEvents(components.cubeUseListener, this)
        server.pluginManager.registerEvents(components.cubeGuiListener, this)
        server.pluginManager.registerEvents(components.itemRecoveryListener, this)
        server.pluginManager.registerEvents(components.potentialStatSyncListener, this)
        server.pluginManager.registerEvents(components.unlockGuiListener, this)

        getCommand("cube")?.setExecutor(components.cubeCommand)
        getCommand("cube")?.tabCompleter = components.cubeCommand

        components.runtimeReloader.reload()

        logger.info("WEnhancement enabled.")
    }

    override fun onDisable() {
        recoverOpenGuiItems()
        cubeRollLogger.close()
        server.onlinePlayers.forEach { player -> ecoStatApplier.clear(player) }
        logger.info("WEnhancement disabled.")
    }

    private fun installComponents(components: WEnhancementComponents) {
        potentialStore = components.potentialStore
        optionRegistry = components.optionRegistry
        ecoStatSyncService = components.ecoStatSyncService
        potentialRoller = components.potentialRoller
        potentialRefreshService = components.potentialRefreshService
        ecoStatApplier = components.ecoStatApplier
        cubeRegistry = components.cubeRegistry
        cubeItemService = components.cubeItemService
        itemRecoveryService = components.itemRecoveryService
        potentialLoreRenderer = components.potentialLoreRenderer
        unlockRegistry = components.unlockRegistry
        unlockItemService = components.unlockItemService
        unlockGui = components.unlockGui
        guiItemRegistry = components.guiItemRegistry
        guiLayoutRegistry = components.guiLayoutRegistry
        guiAnimationRegistry = components.guiAnimationRegistry
        guiAnimationService = components.guiAnimationService
        cubeRollLogger = components.cubeRollLogger
        rerollCubeActionService = components.rerollCubeActionService
    }

    private fun recoverOpenGuiItems() {
        for (player in server.onlinePlayers) {
            val topInventory = player.openInventory.topInventory
            when (val holder = topInventory.holder) {
                is CubeGuiHolder -> {
                    val equipmentSlot = when (holder.type) {
                        CubeGuiType.REROLL -> guiLayoutRegistry.rerollCube.equipmentSlot
                        CubeGuiType.SELECTION -> guiLayoutRegistry.selectionCube.equipmentSlot
                        CubeGuiType.LOCKING -> guiLayoutRegistry.lockingCube.equipmentSlot
                    }

                    val item = if (holder.type == CubeGuiType.SELECTION && holder.pendingSelection != null) {
                        holder.selectionEquipment
                    } else {
                        topInventory.getItem(equipmentSlot)
                    }

                    if (holder.type == CubeGuiType.SELECTION && holder.pendingSelection != null) {
                        val pending = holder.pendingSelection
                        if (item != null && !item.type.isAir) {
                            potentialStore.writePotential(item, pending.oldPotential)
                            potentialLoreRenderer.render(item, pending.oldPotential)
                            itemRecoveryService.store(player.uniqueId, item)
                        }
                        holder.selectionEquipment = null
                    } else {
                        itemRecoveryService.store(player.uniqueId, item)
                    }

                    topInventory.setItem(equipmentSlot, null)
                }

                is UnlockGuiHolder -> {
                    val equipmentSlot = guiLayoutRegistry.unlock.equipmentSlot
                    val item = topInventory.getItem(equipmentSlot)
                    itemRecoveryService.store(player.uniqueId, item)
                    topInventory.setItem(equipmentSlot, null)
                }
            }
        }
    }
}
