package net.wEnhancement

import net.wEnhancement.cube.CubeRegistry
import net.wEnhancement.gui.GuiAnimationRegistry
import net.wEnhancement.gui.GuiItemRegistry
import net.wEnhancement.gui.GuiLayoutRegistry
import net.wEnhancement.options.EcoStatSyncService
import net.wEnhancement.options.OptionRegistry
import net.wEnhancement.unlock.UnlockRegistry

class WEnhancementRuntimeReloader(
    private val ecoStatSyncService: EcoStatSyncService,
    private val optionRegistry: OptionRegistry,
    private val cubeRegistry: CubeRegistry,
    private val unlockRegistry: UnlockRegistry,
    private val guiItemRegistry: GuiItemRegistry,
    private val guiAnimationRegistry: GuiAnimationRegistry,
    private val guiLayoutRegistry: GuiLayoutRegistry
) {
    fun reload() {
        ecoStatSyncService.syncGeneratedOptions()
        optionRegistry.reload()
        cubeRegistry.reload()
        unlockRegistry.reload()
        guiItemRegistry.reload()
        guiAnimationRegistry.reload()
        guiLayoutRegistry.reload()
    }
}