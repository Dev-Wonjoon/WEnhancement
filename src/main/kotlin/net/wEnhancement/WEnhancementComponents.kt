package net.wEnhancement

import net.wEnhancement.command.CubeCommand
import net.wEnhancement.cube.CubeItemService
import net.wEnhancement.cube.CubeRegistry
import net.wEnhancement.cube.RerollCubeActionService
import net.wEnhancement.gui.CubeGuiListener
import net.wEnhancement.gui.GuiAnimationRegistry
import net.wEnhancement.gui.GuiAnimationService
import net.wEnhancement.gui.GuiItemRegistry
import net.wEnhancement.gui.GuiLayoutRegistry
import net.wEnhancement.gui.UnlockGui
import net.wEnhancement.gui.UnlockGuiListener
import net.wEnhancement.item.ItemRecoveryService
import net.wEnhancement.listener.CubeUseListener
import net.wEnhancement.listener.ItemRecoveryListener
import net.wEnhancement.listener.PotentialStatSyncListener
import net.wEnhancement.logging.CubeRollLogger
import net.wEnhancement.lore.PotentialLoreRenderer
import net.wEnhancement.options.EcoStatSyncService
import net.wEnhancement.options.OptionRegistry
import net.wEnhancement.potential.EcoStatApplier
import net.wEnhancement.potential.PotentialPdcStore
import net.wEnhancement.potential.PotentialRefreshService
import net.wEnhancement.potential.PotentialRoller
import net.wEnhancement.unlock.UnlockItemService
import net.wEnhancement.unlock.UnlockRegistry

data class WEnhancementComponents(
    val potentialStore: PotentialPdcStore,
    val optionRegistry: OptionRegistry,
    val ecoStatSyncService: EcoStatSyncService,
    val potentialRoller: PotentialRoller,
    val potentialRefreshService: PotentialRefreshService,
    val ecoStatApplier: EcoStatApplier,
    val cubeRegistry: CubeRegistry,
    val cubeItemService: CubeItemService,
    val itemRecoveryService: ItemRecoveryService,
    val potentialLoreRenderer: PotentialLoreRenderer,
    val unlockRegistry: UnlockRegistry,
    val unlockItemService: UnlockItemService,
    val unlockGui: UnlockGui,
    val guiItemRegistry: GuiItemRegistry,
    val guiLayoutRegistry: GuiLayoutRegistry,
    val guiAnimationRegistry: GuiAnimationRegistry,
    val guiAnimationService: GuiAnimationService,
    val cubeRollLogger: CubeRollLogger,
    val rerollCubeActionService: RerollCubeActionService,
    val cubeCommand: CubeCommand,
    val cubeGuiListener: CubeGuiListener,
    val cubeUseListener: CubeUseListener,
    val itemRecoveryListener: ItemRecoveryListener,
    val potentialStatSyncListener: PotentialStatSyncListener,
    val unlockGuiListener: UnlockGuiListener,
    val runtimeReloader: WEnhancementRuntimeReloader
)
