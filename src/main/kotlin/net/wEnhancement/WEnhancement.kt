package net.wEnhancement

import net.wEnhancement.command.CubeCommand
import net.wEnhancement.cube.CubeItemService
import net.wEnhancement.cube.CubeRegistry
import net.wEnhancement.gui.CubeGuiListener
import net.wEnhancement.gui.GuiItemRegistry
import net.wEnhancement.gui.UnlockGui
import net.wEnhancement.gui.UnlockGuiListener
import net.wEnhancement.listener.CubeUseListener
import net.wEnhancement.listener.PotentialStatSyncListener
import net.wEnhancement.lore.PotentialLoreRenderer
import net.wEnhancement.options.OptionRegistry
import net.wEnhancement.options.EcoStatSyncService
import net.wEnhancement.potential.EcoStatApplier
import net.wEnhancement.potential.PotentialPdcStore
import net.wEnhancement.potential.PotentialRefreshService
import net.wEnhancement.potential.PotentialRoller
import net.wEnhancement.unlock.UnlockItemService
import net.wEnhancement.unlock.UnlockRegistry
import org.bukkit.inventory.ItemStack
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

    lateinit var potentialLoreRenderer: PotentialLoreRenderer

    lateinit var unlockRegistry: UnlockRegistry
        private set

    lateinit var unlockItemService: UnlockItemService
        private set

    lateinit var unlockGui: UnlockGui
        private set

    lateinit var guiItemRegistry: GuiItemRegistry
        private set

    override fun onEnable() {
        saveDefaultConfig()

        potentialStore = PotentialPdcStore(this)
        optionRegistry = OptionRegistry(this)
        ecoStatSyncService = EcoStatSyncService(this)

        potentialLoreRenderer = PotentialLoreRenderer(this, optionRegistry)
        ecoStatApplier = EcoStatApplier(this)
        potentialRefreshService = PotentialRefreshService(this)

        cubeRegistry = CubeRegistry(this)

        cubeItemService = CubeItemService(this, cubeRegistry)
        potentialRoller = PotentialRoller(optionRegistry)

        server.pluginManager.registerEvents(CubeUseListener(this), this)
        server.pluginManager.registerEvents(CubeGuiListener(this), this)
        server.pluginManager.registerEvents(PotentialStatSyncListener(this), this)

        val cubeCommand = CubeCommand(this)
        getCommand("cube")?.setExecutor(cubeCommand)
        getCommand("cube")?.tabCompleter = cubeCommand

        unlockRegistry = UnlockRegistry(this)
        unlockGui = UnlockGui()
        guiItemRegistry = GuiItemRegistry(this)
        server.pluginManager.registerEvents(UnlockGuiListener(this), this)

        ecoStatSyncService.syncGeneratedOptions()
        optionRegistry.reload()
        cubeRegistry.reload()
        unlockRegistry.reload()
        guiItemRegistry.reload()

        unlockItemService = UnlockItemService(this, unlockRegistry)

        logger.info("WEnhancement enabled.")
    }

    override fun onDisable() {
        server.onlinePlayers.forEach { player -> ecoStatApplier.clear(player) }
        logger.info("WEnhancement disabled.")
    }
}
