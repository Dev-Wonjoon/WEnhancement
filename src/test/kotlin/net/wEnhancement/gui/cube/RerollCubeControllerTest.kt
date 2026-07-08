package net.wEnhancement.gui.cube

import io.mockk.Runs
import io.mockk.every
import io.mockk.just
import io.mockk.mockk
import io.mockk.verify
import net.wEnhancement.WEnhancement
import net.wEnhancement.cube.CubeBehavior
import net.wEnhancement.cube.CubeDefinition
import net.wEnhancement.cube.CubeRegistry
import net.wEnhancement.cube.RerollCubeController
import net.wEnhancement.gui.CubeActionHelper
import net.wEnhancement.gui.CubeGuiHolder
import net.wEnhancement.gui.CubeGuiType
import net.wEnhancement.gui.GuiLayoutRegistry
import net.wEnhancement.gui.RerollCubeLayout
import net.wEnhancement.logging.CubeRollLogger
import net.wEnhancement.lore.PotentialLoreRenderer
import net.wEnhancement.options.ItemType
import net.wEnhancement.potential.PotentialGrade
import net.wEnhancement.potential.PotentialLine
import net.wEnhancement.potential.PotentialPdcStore
import net.wEnhancement.potential.PotentialRoller
import net.wEnhancement.potential.RolledPotential
import net.wEnhancement.util.ConfiguredItem
import org.bukkit.Material
import org.bukkit.entity.Player
import org.bukkit.event.inventory.InventoryClickEvent
import org.bukkit.inventory.EquipmentSlot
import org.bukkit.inventory.Inventory
import org.bukkit.inventory.ItemStack
import org.bukkit.inventory.PlayerInventory
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.BeforeEach
import org.mockbukkit.mockbukkit.MockBukkit
import kotlin.test.Test

class RerollCubeControllerTest {

    @BeforeEach
    fun setUp() {
        MockBukkit.mock()
    }

    @AfterEach
    fun tearDown() {
        MockBukkit.unmock()
    }
}