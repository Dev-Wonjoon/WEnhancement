package net.wEnhancement.options

import net.wEnhancement.potential.PotentialGrade
import org.bukkit.configuration.file.YamlConfiguration
import org.bukkit.plugin.Plugin
import org.bukkit.plugin.java.JavaPlugin
import java.io.File

class EcoStatSyncService(
    private val plugin: JavaPlugin
) {
    fun syncGeneratedOptions() {
        if (!plugin.config.getBoolean("eco-sync.enabled", true)) {
            return
        }

        val collectedStats = collectStats()
        val detectedStats = collectedStats
            .filter { stat -> isUsableStatId(stat.id) }
            .filterNot { stat -> excludedStats().contains(stat.id.lowercase()) }

        val stats = detectedStats
            .ifEmpty { knownStats() }
            .sortedBy { stat -> stat.id }

        if (stats.isEmpty()) {
            plugin.logger.info(
                "No eco stats found to sync. Collected ${collectedStats.size} raw candidate(s), " +
                    "${detectedStats.size} usable candidate(s)."
            )
            return
        }

        val file = File(plugin.dataFolder, generatedFileName())
        val config = YamlConfiguration.loadConfiguration(file)
        val root = config.getConfigurationSection("options") ?: config.createSection("options")
        val validOptionIds = stats.map { stat -> optionIdFor(stat.id) }.toSet()

        val removed = if (plugin.config.getBoolean("eco-sync.prune-invalid-generated-options", true)) {
            pruneGeneratedOptions(root, validOptionIds)
        } else {
            0
        }

        var added = 0
        for (stat in stats) {
            val optionId = optionIdFor(stat.id)
            if (root.contains(optionId)) {
                continue
            }

            writeGeneratedOption(root.createSection(optionId), stat)
            added++
        }

        if (added > 0 || removed > 0) {
            config.save(file)
        }

        plugin.logger.info(
            "Synced ${stats.size} eco stats into ${file.name} " +
                "($added added, $removed removed, ${collectedStats.size} raw, ${detectedStats.size} detected)."
        )
    }

    private fun pruneGeneratedOptions(
        root: org.bukkit.configuration.ConfigurationSection,
        validOptionIds: Set<String>
    ): Int {
        var removed = 0

        for (optionId in root.getKeys(false).toList()) {
            val normalizedOptionId = optionIdFor(optionId)
            if (normalizedOptionId in validOptionIds && isUsableStatId(optionId)) {
                continue
            }

            root.set(optionId, null)
            removed++
        }

        return removed
    }

    private fun collectStats(): Set<SyncedStat> {
        val result = linkedSetOf<SyncedStat>()
        result += collectFromLoadedPlugins()
        result += collectFromPluginConfigFolders()
        return result
    }

    private fun collectFromLoadedPlugins(): Set<SyncedStat> {
        val pluginNames = pluginSourceNames()
        val result = linkedSetOf<SyncedStat>()

        for (loadedPlugin in plugin.server.pluginManager.plugins) {
            if (loadedPlugin.name.lowercase() !in pluginNames) {
                continue
            }

            result += collectStatsByReflection(loadedPlugin)
        }

        return result
    }

    private fun collectStatsByReflection(sourcePlugin: Plugin): Set<SyncedStat> {
        val result = linkedSetOf<SyncedStat>()
        val visited = mutableSetOf<Int>()
        val queue = ArrayDeque<Any>()
        queue += sourcePlugin

        repeat(4) {
            if (queue.isEmpty()) {
                return result
            }

            val levelSize = queue.size
            repeat(levelSize) {
                val current = queue.removeFirst()
                if (!visited.add(System.identityHashCode(current))) {
                    return@repeat
                }

                if (isStatLikeObject(current)) {
                    result += statFromObject(current)?.let(::setOf).orEmpty()
                }

                for (method in current.javaClass.methods) {
                    if (method.parameterCount != 0 || method.returnType == Void.TYPE) {
                        continue
                    }

                    val methodName = method.name.lowercase()
                    if (!methodName.contains("stat") && !methodName.contains("registry")) {
                        continue
                    }

                    val value = runCatching { method.invoke(current) }.getOrNull() ?: continue
                    enqueueReflectionValue(value, queue, result)
                }
            }
        }

        return result
    }

    private fun enqueueReflectionValue(
        value: Any,
        queue: ArrayDeque<Any>,
        result: MutableSet<SyncedStat>
    ) {
        when (value) {
            is Map<*, *> -> {
                for ((key, entryValue) in value) {
                    key?.toString()?.takeIf(::isUsableStatId)?.let { id ->
                        result += SyncedStat(id, prettify(id))
                    }
                    entryValue?.let(queue::add)
                }
            }

            is Iterable<*> -> {
                value.filterNotNull().forEach(queue::add)
            }

            is Array<*> -> {
                value.filterNotNull().forEach(queue::add)
            }

            else -> {
                val className = value.javaClass.name.lowercase()
                if (className.contains("stat") || className.contains("registry")) {
                    queue += value
                }
            }
        }
    }

    private fun statFromObject(value: Any): SyncedStat? {
        val id = readStringProperty(value, "id")
            ?: readStringProperty(value, "key")
            ?: readStringProperty(value, "name")
            ?: return null

        if (!isUsableStatId(id)) {
            return null
        }

        val display = readStringProperty(value, "displayName")
            ?: readStringProperty(value, "display")
            ?: prettify(id)

        return SyncedStat(id, display)
    }

    private fun readStringProperty(value: Any, propertyName: String): String? {
        val getterNames = listOf(
            propertyName,
            "get${propertyName.replaceFirstChar { it.uppercaseChar() }}"
        )

        for (getterName in getterNames) {
            val method = value.javaClass.methods.firstOrNull { method ->
                method.name == getterName && method.parameterCount == 0
            } ?: continue

            val result = runCatching { method.invoke(value) }.getOrNull() ?: continue
            val text = result.toString().trim()
            if (text.isNotBlank()) {
                return text
            }
        }

        val field = runCatching { value.javaClass.getDeclaredField(propertyName) }.getOrNull()
            ?: return null

        return runCatching {
            field.isAccessible = true
            field.get(value)?.toString()?.trim()
        }.getOrNull()?.takeIf { it.isNotBlank() }
    }

    private fun collectFromPluginConfigFolders(): Set<SyncedStat> {
        val result = linkedSetOf<SyncedStat>()
        val pluginsFolder = plugin.dataFolder.parentFile ?: return result

        for (sourceName in pluginSourceNames()) {
            val folder = pluginsFolder.listFiles()
                ?.firstOrNull { file -> file.isDirectory && file.name.equals(sourceName, ignoreCase = true) }
                ?: continue

            folder.walkTopDown()
                .maxDepth(4)
                .filter { file -> file.isFile && file.extension.equals("yml", ignoreCase = true) }
                .forEach { file -> result += collectStatsFromYaml(file) }
        }

        return result
    }

    private fun collectStatsFromYaml(file: File): Set<SyncedStat> {
        val result = linkedSetOf<SyncedStat>()
        val config = runCatching { YamlConfiguration.loadConfiguration(file) }.getOrNull()
            ?: return result

        val statsSection = config.getConfigurationSection("stats")
        if (statsSection != null) {
            for (key in statsSection.getKeys(false)) {
                if (isUsableStatId(key)) {
                    result += SyncedStat(key, prettify(key))
                }
            }
        }

        for (key in listOf("enabled-stats", "disabled-stats", "custom-stats")) {
            config.getStringList(key)
                .filter(::isUsableStatId)
                .mapTo(result) { statId -> SyncedStat(statId, prettify(statId)) }
        }

        return result
    }

    private fun writeGeneratedOption(
        section: org.bukkit.configuration.ConfigurationSection,
        stat: SyncedStat
    ) {
        val profile = profileFor(stat)

        section.set("category", profile.category)
        section.set(
            "display",
            profile.display
        )
        section.set("stat", stat.id)
        section.set("operation", profile.operation)
        section.set("item-types", profile.itemTypes)
        section.set("require-stat-exists", true)
        section.set("generated-by", "WEnhancement eco-sync")

        val gradesSection = section.createSection("grades")
        for (grade in PotentialGrade.entries) {
            val gradeSection = gradesSection.createSection(grade.name.lowercase())
            val path = "eco-sync.defaults.grades.${grade.name.lowercase()}"
            gradeSection.set("min", plugin.config.getInt("$path.min", defaultMinFor(grade)))
            gradeSection.set("max", plugin.config.getInt("$path.max", defaultMaxFor(grade)))
            gradeSection.set("weight", plugin.config.getInt("$path.weight", defaultWeightFor(grade)))
        }
    }

    private fun pluginSourceNames(): Set<String> {
        return plugin.config.getStringList("eco-sync.sources")
            .ifEmpty { listOf("eco", "libreforge", "EcoSkills", "EcoItems") }
            .map { it.lowercase() }
            .toSet()
    }

    private fun excludedStats(): Set<String> {
        return plugin.config.getStringList("eco-sync.excluded-stats")
            .map { it.lowercase() }
            .toSet()
    }

    private fun knownStats(): Set<SyncedStat> {
        val configuredStats = plugin.config.getStringList("eco-sync.known-stats")
            .map(::normalizeStatId)
            .filter(::isUsableStatId)
            .mapTo(linkedSetOf()) { statId -> SyncedStat(statId, prettify(statId)) }

        if (configuredStats.isNotEmpty()) {
            return configuredStats
        }

        return linkedSetOf(
            SyncedStat("attack_damage", "공격력"),
            SyncedStat("attack_speed", "공격 속도"),
            SyncedStat("crit_chance", "치명타 확률"),
            SyncedStat("crit_damage", "치명타 피해"),
            SyncedStat("armor", "방어력"),
            SyncedStat("armor_toughness", "방어 강도"),
            SyncedStat("health", "체력"),
            SyncedStat("movement_speed", "이동 속도"),
            SyncedStat("mana", "마나"),
            SyncedStat("luck", "행운"),
            SyncedStat("dodge_chance", "회피율")
        )
    }

    private fun generatedFileName(): String {
        return plugin.config.getString("eco-sync.generated-options-file", "options.generated.yml")
            ?: "options.generated.yml"
    }

    private fun optionIdFor(statId: String): String {
        return statId
            .lowercase()
            .replace(Regex("[^a-z0-9_]+"), "_")
            .trim('_')
            .ifBlank { "eco_stat" }
    }

    private fun looksLikeStatId(value: String): Boolean {
        val id = value.trim()
        if (id.length !in 2..64) {
            return false
        }

        return id.matches(Regex("[a-z][a-z0-9_.:-]*"))
    }

    private fun isUsableStatId(value: String): Boolean {
        val id = normalizeStatId(value)
        if (!looksLikeStatId(id)) {
            return false
        }

        if (id in pluginSourceNames()) {
            return false
        }

        if (id in builtInIgnoredStatIds()) {
            return false
        }

        return statKeywordProfile(id) != null
    }

    private fun isStatLikeObject(value: Any): Boolean {
        if (value is Plugin) {
            return false
        }

        val className = value.javaClass.name.lowercase()
        return className.contains("stat") ||
            className.contains("attribute") ||
            className.contains("modifier")
    }

    private fun normalizeStatId(value: String): String {
        return value.trim()
            .replace(" ", "_")
            .replace(Regex("[^A-Za-z0-9_.:-]+"), "_")
            .lowercase()
            .trim('_')
    }

    private fun profileFor(stat: SyncedStat): StatProfile {
        val normalizedId = normalizeStatId(stat.id)
        return statKeywordProfile(normalizedId)
            ?: StatProfile(
                category = plugin.config.getString("eco-sync.defaults.category", "eco") ?: "eco",
                display = (plugin.config.getString("eco-sync.defaults.display-format", "%stat% +%value%")
                    ?: "%stat% +%value%").replace("%stat%", stat.display),
                operation = plugin.config.getString("eco-sync.defaults.operation", "add") ?: "add",
                itemTypes = plugin.config.getStringList("eco-sync.defaults.item-types")
                    .ifEmpty { listOf("weapon", "armor", "tool", "accessory") }
            )
    }

    private fun statKeywordProfile(statId: String): StatProfile? {
        return when {
            statId.contains("attack_speed") || statId.contains("attackspeed") -> {
                StatProfile("combat", "공격 속도 +%value%", "add", listOf("weapon", "tool"))
            }

            statId.contains("crit") && statId.contains("damage") -> {
                StatProfile("combat", "치명타 피해 +%value%%", "percent", listOf("weapon", "accessory"))
            }

            statId.contains("attack_damage") ||
                statId.contains("damage") ||
                statId.contains("strength") ||
                statId == "attack" -> {
                StatProfile("combat", "공격력 +%value%", "add", listOf("weapon", "accessory"))
            }

            statId.contains("crit") && (statId.contains("chance") || statId.contains("rate")) -> {
                StatProfile("combat", "치명타 확률 +%value%%", "percent", listOf("weapon", "accessory"))
            }

            statId.contains("armor_toughness") || statId.contains("toughness") -> {
                StatProfile("defense", "방어 강도 +%value%", "add", listOf("armor"))
            }

            statId.contains("armor") || statId.contains("defense") -> {
                StatProfile("defense", "방어력 +%value%", "add", listOf("armor"))
            }

            statId.contains("health") || statId == "hp" || statId.contains("max_hp") -> {
                StatProfile("defense", "체력 +%value%%", "percent", listOf("armor", "accessory"))
            }

            statId.contains("movement_speed") || statId.contains("move_speed") || statId == "speed" -> {
                StatProfile("utility", "이동 속도 +%value%%", "percent", listOf("armor", "tool", "accessory"))
            }

            statId.contains("luck") -> {
                StatProfile("utility", "행운 +%value%", "add", listOf("tool", "accessory"))
            }

            statId.contains("mana") -> {
                StatProfile("magic", "마나 +%value%", "add", listOf("armor", "accessory"))
            }

            statId.contains("dodge") || statId.contains("evasion") -> {
                StatProfile("defense", "회피율 +%value%%", "percent", listOf("armor", "accessory"))
            }

            else -> null
        }
    }

    private fun builtInIgnoredStatIds(): Set<String> {
        return setOf(
            "name",
            "display",
            "display_name",
            "id",
            "key",
            "version",
            "author",
            "authors",
            "description",
            "plugin",
            "enabled",
            "disabled",
            "reload",
            "config"
        )
    }

    private fun prettify(statId: String): String {
        return statId
            .replace(Regex("[_.:-]+"), " ")
            .split(" ")
            .filter { it.isNotBlank() }
            .joinToString(" ") { part -> part.replaceFirstChar { it.uppercaseChar() } }
    }

    private fun defaultMinFor(grade: PotentialGrade): Int {
        return when (grade) {
            PotentialGrade.RARE -> 1
            PotentialGrade.EPIC -> 3
            PotentialGrade.UNIQUE -> 5
            PotentialGrade.LEGENDARY -> 8
        }
    }

    private fun defaultMaxFor(grade: PotentialGrade): Int {
        return when (grade) {
            PotentialGrade.RARE -> 2
            PotentialGrade.EPIC -> 4
            PotentialGrade.UNIQUE -> 7
            PotentialGrade.LEGENDARY -> 10
        }
    }

    private fun defaultWeightFor(grade: PotentialGrade): Int {
        return when (grade) {
            PotentialGrade.RARE -> 80
            PotentialGrade.EPIC -> 60
            PotentialGrade.UNIQUE -> 40
            PotentialGrade.LEGENDARY -> 20
        }
    }

    private data class SyncedStat(
        val id: String,
        val display: String
    )

    private data class StatProfile(
        val category: String,
        val display: String,
        val operation: String,
        val itemTypes: List<String>
    )
}
