package net.wEnhancement

import net.wEnhancement.command.CubeCommand
import net.wEnhancement.cube.CubeItemService
import net.wEnhancement.cube.CubeRegistry
import net.wEnhancement.cube.LockingCubeController
import net.wEnhancement.cube.LockingCubeService
import net.wEnhancement.cube.RerollCubeController
import net.wEnhancement.cube.RerollCubeService
import net.wEnhancement.cube.SelectionCubeService
import net.wEnhancement.gui.CubeActionHelper
import net.wEnhancement.gui.CubeGuiListener
import net.wEnhancement.gui.GuiAnimationRegistry
import net.wEnhancement.gui.GuiAnimationService
import net.wEnhancement.gui.GuiItemRegistry
import net.wEnhancement.gui.GuiLayoutRegistry
import net.wEnhancement.gui.UnlockGui
import net.wEnhancement.gui.UnlockGuiListener
import net.wEnhancement.cube.SelectionCubeController
import net.wEnhancement.gui.cube.LockingGuiHandler
import net.wEnhancement.gui.cube.RerollGuiHandler
import net.wEnhancement.gui.cube.SelectionGuiHandler
import net.wEnhancement.logging.CubeRollEventPublisher
import net.wEnhancement.item.ItemRecoveryService
import net.wEnhancement.listener.CubeUseListener
import net.wEnhancement.listener.ItemRecoveryListener
import net.wEnhancement.listener.PotentialStatSyncListener
import net.wEnhancement.logging.CubeRollHttpLoggerConfig
import net.wEnhancement.logging.CubeRollLoggerFactory
import net.wEnhancement.lore.PotentialLoreRenderer
import net.wEnhancement.options.EcoStatSyncService
import net.wEnhancement.options.OptionRegistry
import net.wEnhancement.potential.EcoStatApplier
import net.wEnhancement.potential.PotentialPdcStore
import net.wEnhancement.potential.PotentialRefreshService
import net.wEnhancement.potential.PotentialRoller
import net.wEnhancement.unlock.UnlockItemService
import net.wEnhancement.unlock.UnlockRegistry

class WEnhancementCompositionRoot(
    private val plugin: WEnhancement
) {
    fun build(): WEnhancementComponents {
        val potentialStore = PotentialPdcStore(plugin)
        val optionRegistry = OptionRegistry(plugin)
        val ecoStatSyncService = EcoStatSyncService(plugin)
        val cubeRollLogger = CubeRollLoggerFactory.create(
            CubeRollHttpLoggerConfig.from(plugin.config)
        )
        val cubeRollEventPublisher = CubeRollEventPublisher(
            cubeRollLogger = cubeRollLogger,
            logger = plugin.logger,
        )

        val potentialLoreRenderer = PotentialLoreRenderer(plugin, optionRegistry)
        val ecoStatApplier = EcoStatApplier(plugin)
        val potentialRefreshService = PotentialRefreshService(plugin)

        val cubeRegistry = CubeRegistry(plugin)
        val cubeItemService = CubeItemService(plugin, cubeRegistry)
        val itemRecoveryService = ItemRecoveryService(plugin)
        val potentialRoller = PotentialRoller(optionRegistry)

        val guiLayoutRegistry = GuiLayoutRegistry(plugin)
        val unlockRegistry = UnlockRegistry(plugin)
        val unlockGui = UnlockGui()
        val guiItemRegistry = GuiItemRegistry(plugin)
        val guiAnimationRegistry = GuiAnimationRegistry(plugin)
        val guiAnimationService = GuiAnimationService(plugin)

        val unlockItemService = UnlockItemService(plugin, unlockRegistry)

        val cubeActionHelper = CubeActionHelper(plugin)

        val rerollCubeService = RerollCubeService(
            finalGradeRoller = cubeRegistry::rollFinalGrade,
            potentialRoller = { grade, itemType, lineCount ->
                potentialRoller.roll(
                    grade = grade,
                    itemType = itemType,
                    lineCount = lineCount,
                    allowDuplicateOptions = true
                )
            }
        )

        val selectionCubeService = SelectionCubeService(
            finalGradeRoller = cubeRegistry::rollFinalGrade,
            potentialRoller = { grade, itemType, lineCount ->
                potentialRoller.roll(
                    grade = grade,
                    itemType = itemType,
                    lineCount = lineCount,
                    allowDuplicateOptions = true
                )
            }
        )

        val lockingCubeService = LockingCubeService(
            finalGradeRoller = cubeRegistry::rollFinalGrade,
            potentialRoller = { current, itemType, lockedLineIndexes ->
                potentialRoller.rerollUnlockedLines(
                    current = current,
                    itemType = itemType,
                    lockedLineIndexes = lockedLineIndexes,
                    allowDuplicateOptions = true,
                )
            }
        )

        val rerollController = RerollCubeController(
            rerollService = rerollCubeService,
        )

        val selectionController = SelectionCubeController(
            selectionService = selectionCubeService,
        )

        val lockingController = LockingCubeController(
            lockingCubeService = lockingCubeService,
        )

        val rerollGuiHandler = RerollGuiHandler(
            layoutRegistry = guiLayoutRegistry,
            potentialStore = potentialStore,
            potentialLoreRenderer = potentialLoreRenderer,
            cubeRollEventPublisher = cubeRollEventPublisher,
            actionHelper = cubeActionHelper,
            controller = rerollController,
        )

        val cubeGuiListener = CubeGuiListener(
            plugin = plugin,
            rerollGuiListener = rerollGuiHandler,
            selectionGuiHandler = SelectionGuiHandler(
                plugin = plugin,
                actionHelper = cubeActionHelper,
                controller = selectionController,
                cubeRollEventPublisher = cubeRollEventPublisher,
            ),
            lockingGuiHandler = LockingGuiHandler(
                layoutRegistry = guiLayoutRegistry,
                potentialStore = potentialStore,
                potentialLoreRenderer = potentialLoreRenderer,
                cubeRollEventPublisher = cubeRollEventPublisher,
                actionHelper = cubeActionHelper,
                controller = lockingController,
            ),
        )

        val cubeCommand = CubeCommand(plugin)

        val runtimeReloader = WEnhancementRuntimeReloader(
            ecoStatSyncService = ecoStatSyncService,
            optionRegistry = optionRegistry,
            cubeRegistry = cubeRegistry,
            unlockRegistry = unlockRegistry,
            guiItemRegistry = guiItemRegistry,
            guiAnimationRegistry = guiAnimationRegistry,
            guiLayoutRegistry = guiLayoutRegistry,
        )

        return WEnhancementComponents(
            potentialStore = potentialStore,
            optionRegistry = optionRegistry,
            ecoStatSyncService = ecoStatSyncService,
            potentialRoller = potentialRoller,
            potentialRefreshService = potentialRefreshService,
            ecoStatApplier = ecoStatApplier,
            cubeRegistry = cubeRegistry,
            cubeItemService = cubeItemService,
            itemRecoveryService = itemRecoveryService,
            potentialLoreRenderer = potentialLoreRenderer,
            unlockRegistry = unlockRegistry,
            unlockItemService = unlockItemService,
            unlockGui = unlockGui,
            guiItemRegistry = guiItemRegistry,
            guiLayoutRegistry = guiLayoutRegistry,
            guiAnimationRegistry = guiAnimationRegistry,
            guiAnimationService = guiAnimationService,
            cubeRollLogger = cubeRollLogger,
            cubeCommand = cubeCommand,
            cubeGuiListener = cubeGuiListener,
            cubeUseListener = CubeUseListener(plugin),
            itemRecoveryListener = ItemRecoveryListener(plugin),
            potentialStatSyncListener = PotentialStatSyncListener(plugin),
            unlockGuiListener = UnlockGuiListener(
                plugin = plugin,
                cubeRollEventPublisher = cubeRollEventPublisher,
            ),
            runtimeReloader = runtimeReloader,
        )
    }
}
