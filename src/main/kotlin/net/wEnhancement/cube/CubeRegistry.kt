package net.wEnhancement.cube

import net.wEnhancement.potential.PotentialGrade
import net.wEnhancement.util.ConfiguredItemReader
import org.bukkit.configuration.file.YamlConfiguration
import org.bukkit.plugin.java.JavaPlugin
import java.io.File
import kotlin.random.Random

class CubeRegistry(
    private val plugin: JavaPlugin,
    private val random: Random = Random.Default
) {
    private val cubes = mutableMapOf<String, CubeDefinition>()

    fun reload() {
        cubes.clear()

        val file = File(plugin.dataFolder, "cubes.yml")
        if(!file.exists()) {
            plugin.saveResource("cubes.yml", false)
        }

        val config = YamlConfiguration.loadConfiguration(file)
        val root = config.getConfigurationSection("cubes") ?: return

        for(cubeId in root.getKeys(false)) {
            val section = root.getConfigurationSection(cubeId) ?: continue

            val behavior = CubeBehavior.parse(section.getString("behavior"))
            if(behavior == null) {
                plugin.logger.warning("Invalid cube behavior: $cubeId")
                continue
            }

            val allowedGrades = section.getStringList("allowed-grades")
                .mapNotNull { PotentialGrade.parse(it) }
                .toSet()

            val gradeUpSection = section.getConfigurationSection("grade-up")
            val gradeUpChances = mutableMapOf<PotentialGrade, Double>()

            if(gradeUpSection != null) {
                for(gradeKey in gradeUpSection.getKeys(false)) {
                    val grade = PotentialGrade.parse(gradeKey) ?: continue
                    gradeUpChances[grade] = gradeUpSection.getDouble(gradeKey, 0.0)
                }
            }

            val lockCostSection = section.getConfigurationSection("lock-costs")
            val lockCosts = mutableMapOf<Int, Int>()

            if(lockCostSection != null) {
                for(key in lockCostSection.getKeys(false)) {
                    val lockedLines = key.toIntOrNull() ?: continue
                    lockCosts[lockedLines] = lockCostSection.getInt(key)
                }
            }

            cubes[cubeId] = CubeDefinition(
                id = cubeId,
                display = section.getString("display", cubeId) ?: cubeId,
                behavior = behavior,
                consume = section.getInt("consume", 1),
                allowInitialRoll = section.getBoolean("allow-initial-roll", false),
                allowedGrades = allowedGrades,
                gradeUpChances = gradeUpChances,
                forceSelectionGui = section.getBoolean("force-selection-gui", false),
                persistPending = section.getBoolean("persist-pending", false),
                maxLockedLines = section.getInt("max-locked-lines", 0),
                lockCosts = lockCosts,
                item = ConfiguredItemReader.read(section.getConfigurationSection("item")),
            )
        }

        plugin.logger.info("Loaded ${cubes.size} cubes.")
    }

    fun get(id: String): CubeDefinition? {
        return cubes[id]
    }

    fun all(): Collection<CubeDefinition> {
        return cubes.values
    }

    fun rollFinalGrade(
        cube: CubeDefinition,
        currentGrade: PotentialGrade,
    ): PotentialGrade {
        val chance = cube.gradeUpChances[currentGrade] ?: 0.0

        if(chance <= 0.0) {
            return currentGrade
        }

        val shouldUpgrade = random.nextDouble() < chance
        if(!shouldUpgrade) {
            return currentGrade
        }

        return nextGrade(currentGrade)
    }

    private fun nextGrade(grade: PotentialGrade): PotentialGrade {
        return when (grade) {
            PotentialGrade.RARE -> PotentialGrade.EPIC
            PotentialGrade.EPIC -> PotentialGrade.UNIQUE
            PotentialGrade.UNIQUE -> PotentialGrade.LEGENDARY
            PotentialGrade.LEGENDARY -> PotentialGrade.LEGENDARY
        }
    }
}