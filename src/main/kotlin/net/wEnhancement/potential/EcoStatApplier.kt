package net.wEnhancement.potential

import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import net.wEnhancement.WEnhancement
import net.wEnhancement.options.OptionDefinition
import org.bukkit.NamespacedKey
import org.bukkit.entity.Player
import org.bukkit.inventory.ItemStack
import org.bukkit.persistence.PersistentDataType
import java.nio.charset.StandardCharsets
import java.util.UUID

class EcoStatApplier(
    private val plugin: WEnhancement
) {
    private val gson = Gson()
    private val appliedModifiersKey = NamespacedKey(plugin, "eco_stat_modifier_ids")
    private val uuidListType = object : TypeToken<List<String>>() {}.type

    fun refresh(player: Player) {
        clear(player)

        if (!plugin.config.getBoolean("eco-stat-application.enabled", true)) {
            return
        }

        val bridge = EcoSkillsBridge.load(plugin) ?: return
        val totals = collectTotals(player)
        if (totals.isEmpty()) {
            return
        }

        val appliedIds = mutableListOf<String>()
        val modifiers = bridge.modifiers(player)

        for ((key, amount) in totals) {
            val stat = bridge.stat(key.statId) ?: continue
            val modifierId = modifierId(player.uniqueId, key)
            val modifier = bridge.modifier(modifierId, stat, amount, key.operation)
                ?: continue

            bridge.addModifier(modifiers, modifier)
            appliedIds += modifierId.toString()
        }

        writeAppliedIds(player, appliedIds)
    }

    fun clear(player: Player) {
        val ids = readAppliedIds(player)
        if (ids.isEmpty()) {
            return
        }

        val bridge = EcoSkillsBridge.load(plugin)
        if (bridge != null) {
            val modifiers = bridge.modifiers(player)
            for (id in ids) {
                runCatching {
                    bridge.removeModifier(modifiers, UUID.fromString(id))
                }
            }
        }

        player.persistentDataContainer.remove(appliedModifiersKey)
    }

    private fun collectTotals(player: Player): Map<EcoModifierKey, Double> {
        val totals = linkedMapOf<EcoModifierKey, Double>()

        for (item in equippedItems(player)) {
            if (plugin.potentialStore.hasPendingSelection(item)) {
                continue
            }

            val potential = plugin.potentialStore.readPotential(item) ?: continue
            for (line in potential.lines) {
                val option = plugin.optionRegistry.get(line.optionId) ?: continue
                if (isNativeBukkitStat(option) && !plugin.config.getBoolean("eco-stat-application.apply-native-stat-aliases", false)) {
                    continue
                }

                val statId = ecoStatIdFor(option) ?: continue
                val operation = operationFor(option)
                val key = EcoModifierKey(statId, operation)
                totals[key] = (totals[key] ?: 0.0) + line.value.toDouble()
            }
        }

        return totals
    }

    private fun equippedItems(player: Player): List<ItemStack> {
        val inventory = player.inventory
        return buildList {
            add(inventory.itemInMainHand)
            add(inventory.itemInOffHand)
            addAll(inventory.armorContents.filterNotNull())
        }.filter { item -> !item.type.isAir }
    }

    private fun isNativeBukkitStat(option: OptionDefinition): Boolean {
        return when (option.stat.lowercase()) {
            "strength",
            "attack_damage",
            "damage",
            "attack_speed",
            "health",
            "max_health",
            "movement_speed",
            "speed",
            "armor",
            "defense",
            "armor_toughness",
            "luck" -> true

            else -> false
        }
    }

    private fun ecoStatIdFor(option: OptionDefinition): String? {
        val id = option.stat.lowercase()
        val aliases = plugin.config.getStringList("eco-stat-application.aliases.$id")
            .map { it.lowercase() }

        return aliases.firstOrNull() ?: when (id) {
            "attack_damage", "damage" -> "strength"
            "armor" -> "defense"
            "movement_speed", "move_speed" -> "speed"
            "max_health" -> "health"
            else -> id
        }
    }

    private fun operationFor(option: OptionDefinition): String {
        return plugin.config.getString("eco-stat-application.operation", "ADD") ?: "ADD"
    }

    private fun modifierId(playerId: UUID, key: EcoModifierKey): UUID {
        val raw = "wenhancement:${playerId}:${key.statId}:${key.operation}"
        return UUID.nameUUIDFromBytes(raw.toByteArray(StandardCharsets.UTF_8))
    }

    private fun readAppliedIds(player: Player): List<String> {
        val raw = player.persistentDataContainer.get(appliedModifiersKey, PersistentDataType.STRING)
            ?: return emptyList()

        return runCatching {
            gson.fromJson<List<String>>(raw, uuidListType)
        }.getOrDefault(emptyList())
    }

    private fun writeAppliedIds(player: Player, ids: List<String>) {
        if (ids.isEmpty()) {
            player.persistentDataContainer.remove(appliedModifiersKey)
            return
        }

        player.persistentDataContainer.set(
            appliedModifiersKey,
            PersistentDataType.STRING,
            gson.toJson(ids)
        )
    }

    private data class EcoModifierKey(
        val statId: String,
        val operation: String
    )

    private class EcoSkillsBridge private constructor(
        private val statsInstance: Any,
        private val statsGetMethod: java.lang.reflect.Method,
        private val statModifierClass: Class<*>,
        private val modifierOperationClass: Class<*>,
        private val statModifiersConstructor: java.lang.reflect.Constructor<*>,
        private val addMethod: java.lang.reflect.Method,
        private val removeMethod: java.lang.reflect.Method
    ) {
        fun stat(statId: String): Any? {
            return runCatching { statsGetMethod.invoke(statsInstance, statId) }.getOrNull()
        }

        fun modifiers(player: Player): Any {
            return statModifiersConstructor.newInstance(player)
        }

        fun modifier(id: UUID, stat: Any, amount: Double, operationName: String): Any? {
            val operation = runCatching {
                java.lang.Enum.valueOf(
                    modifierOperationClass.asSubclass(Enum::class.java),
                    operationName.uppercase()
                )
            }.getOrNull() ?: return null

            return statModifierClass
                .constructors
                .firstOrNull { constructor -> constructor.parameterCount == 4 }
                ?.newInstance(id, stat, amount, operation)
        }

        fun addModifier(modifiers: Any, modifier: Any) {
            addMethod.invoke(modifiers, modifier)
        }

        fun removeModifier(modifiers: Any, id: UUID) {
            removeMethod.invoke(modifiers, id)
        }

        companion object {
            fun load(plugin: WEnhancement): EcoSkillsBridge? {
                val ecoSkillsPlugin = plugin.server.pluginManager.getPlugin("EcoSkills")
                if (ecoSkillsPlugin == null) {
                    return null
                }

                return runCatching {
                    val classLoader = ecoSkillsPlugin.javaClass.classLoader
                    val statsClass = Class.forName("com.willfp.ecoskills.stats.Stats", true, classLoader)
                    val statModifierClass = Class.forName("com.willfp.ecoskills.api.modifiers.StatModifier", true, classLoader)
                    val modifierOperationClass = Class.forName("com.willfp.ecoskills.api.modifiers.ModifierOperation", true, classLoader)
                    val statModifiersClass = Class.forName("com.willfp.ecoskills.stats.StatModifiers", true, classLoader)

                    EcoSkillsBridge(
                        statsInstance = statsClass.getField("INSTANCE").get(null),
                        statsGetMethod = statsClass.getMethod("get", String::class.java),
                        statModifierClass = statModifierClass,
                        modifierOperationClass = modifierOperationClass,
                        statModifiersConstructor = statModifiersClass.getConstructor(Player::class.java),
                        addMethod = statModifiersClass.getMethod("add", statModifierClass),
                        removeMethod = statModifiersClass.getMethod("remove", UUID::class.java)
                    )
                }.onFailure { error ->
                    plugin.logger.warning("EcoSkills stat bridge is unavailable: ${error.message}")
                }.getOrNull()
            }
        }
    }
}
