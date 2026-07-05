package net.wEnhancement.potential

import net.wEnhancement.options.OptionDefinition
import net.wEnhancement.options.OptionOperation
import net.wEnhancement.options.OptionRegistry
import net.wEnhancement.options.ItemTypeDetector
import org.bukkit.NamespacedKey
import org.bukkit.attribute.Attribute
import org.bukkit.attribute.AttributeModifier
import org.bukkit.inventory.EquipmentSlot
import org.bukkit.inventory.EquipmentSlotGroup
import org.bukkit.inventory.ItemStack
import org.bukkit.plugin.java.JavaPlugin

class PotentialAttributeApplier(
    private val plugin: JavaPlugin,
    private val optionRegistry: OptionRegistry
) {
    fun apply(item: ItemStack, potential: RolledPotential) {
        val meta = item.itemMeta ?: return
        val hadNonPotentialModifiers = hasNonPotentialModifiers(meta)
        clearExistingModifiers(meta)

        if (!hadNonPotentialModifiers && !meta.hasAttributeModifiers()) {
            addDefaultAttributeModifiers(item, meta)
        }

        val totals = linkedMapOf<AttributeKey, Double>()

        for(line in potential.lines) {
            val option = optionRegistry.get(line.optionId) ?: continue
            val attribute = attributeFor(option) ?: continue
            val key = AttributeKey(
                attribute = attribute,
                operation = operationFor(option),
                slotGroup = slotGroupFor(item, attribute),
            )

            totals[key] = (totals[key] ?: 0.0) + amountFor(option, line.value)
        }

        totals.entries.forEachIndexed { index, entry ->
            val key = entry.key
            val amount = entry.value
            val modifier = AttributeModifier(
                NamespacedKey(plugin, "potential_$index"),
                amount,
                key.operation,
                key.slotGroup
            )

            meta.addAttributeModifier(key.attribute, modifier)
        }

        item.itemMeta = meta
    }

    fun clear(item: ItemStack) {
        val meta = item.itemMeta ?: return
        clearExistingModifiers(meta)
        item.itemMeta = meta
    }

    private fun hasNonPotentialModifiers(meta: org.bukkit.inventory.meta.ItemMeta): Boolean {
        val modifiers = meta.attributeModifiers ?: return false
        return modifiers.entries().any { entry -> !isPotentialModifier(entry.value) }
    }

    private fun addDefaultAttributeModifiers(
        item: ItemStack,
        meta: org.bukkit.inventory.meta.ItemMeta
    ) {
        for (slot in EquipmentSlot.entries) {
            val defaults = item.type.getDefaultAttributeModifiers(slot)
            for ((attribute, modifier) in defaults.entries()) {
                meta.addAttributeModifier(attribute, modifier)
            }
        }
    }

    private fun clearExistingModifiers(meta: org.bukkit.inventory.meta.ItemMeta) {
        val modifiers = meta.attributeModifiers ?: return
        val toRemove = modifiers.entries()
            .filter { entry -> isPotentialModifier(entry.value) }

        for ((attribute, modifier) in toRemove) {
            meta.removeAttributeModifier(attribute, modifier)
        }
    }

    private fun isPotentialModifier(modifier: AttributeModifier): Boolean {
        val key = modifier.key
        return key.namespace == plugin.name.lowercase() && key.key.startsWith("potential_")
    }

    private fun attributeFor(option: OptionDefinition): Attribute? {
        return when (option.stat.lowercase()) {
            "strength", "attack_damage", "damage" -> Attribute.ATTACK_DAMAGE
            "attack_speed" -> Attribute.ATTACK_SPEED
            "health", "max_health" -> Attribute.MAX_HEALTH
            "movement_speed", "speed" -> Attribute.MOVEMENT_SPEED
            "armor", "defense" -> Attribute.ARMOR
            "armor_toughness" -> Attribute.ARMOR_TOUGHNESS
            "luck" -> Attribute.LUCK
            else -> null
        }
    }

    private fun amountFor(option: OptionDefinition, value: Int): Double {
        return when (option.operation) {
            OptionOperation.ADD -> value.toDouble()
            OptionOperation.PERCENT -> value.toDouble() / 100.0
        }
    }

    private fun operationFor(option: OptionDefinition): AttributeModifier.Operation {
        return when (option.operation) {
            OptionOperation.ADD -> AttributeModifier.Operation.ADD_NUMBER
            OptionOperation.PERCENT -> AttributeModifier.Operation.MULTIPLY_SCALAR_1
        }
    }

    private fun slotGroupFor(item: ItemStack, attribute: Attribute): EquipmentSlotGroup {
        return when (attribute) {
            Attribute.ATTACK_DAMAGE,
            Attribute.ATTACK_SPEED -> EquipmentSlotGroup.MAINHAND

            Attribute.ARMOR,
            Attribute.ARMOR_TOUGHNESS -> ItemTypeDetector.slotGroup(item)

            else -> ItemTypeDetector.slotGroup(item)
        }
    }

    private data class AttributeKey(
        val attribute: Attribute,
        val operation: AttributeModifier.Operation,
        val slotGroup: EquipmentSlotGroup,
    )
}
