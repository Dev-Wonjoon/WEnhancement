package net.wEnhancement.options

import org.bukkit.Material
import org.bukkit.inventory.EquipmentSlotGroup
import org.bukkit.inventory.ItemStack

object ItemTypeDetector {
    fun detect(item: ItemStack): ItemType? {
        val materialName = item.type.name

        return when {
            isArmor(materialName) -> ItemType.ARMOR
            isWeapon(materialName) -> ItemType.WEAPON
            isTool(materialName) -> ItemType.TOOL
            else -> null
        }
    }

    fun slotGroup(item: ItemStack): EquipmentSlotGroup {
        return when {
            item.type.name.endsWith("_HELMET") -> EquipmentSlotGroup.HEAD
            item.type.name.endsWith("_CHESTPLATE") || item.type == Material.ELYTRA -> EquipmentSlotGroup.CHEST
            item.type.name.endsWith("_LEGGINGS") -> EquipmentSlotGroup.LEGS
            item.type.name.endsWith("_BOOTS") -> EquipmentSlotGroup.FEET
            isWeapon(item.type.name) || isTool(item.type.name) -> EquipmentSlotGroup.MAINHAND
            else -> EquipmentSlotGroup.ANY
        }
    }

    private fun isArmor(materialName: String): Boolean {
        return materialName.endsWith("_HELMET") ||
            materialName.endsWith("_CHESTPLATE") ||
            materialName.endsWith("_LEGGINGS") ||
            materialName.endsWith("_BOOTS") ||
            materialName == "ELYTRA"
    }

    private fun isWeapon(materialName: String): Boolean {
        return materialName.endsWith("_SWORD") ||
            materialName.endsWith("_AXE") ||
            materialName == "BOW" ||
            materialName == "CROSSBOW" ||
            materialName == "TRIDENT" ||
            materialName == "MACE"
    }

    private fun isTool(materialName: String): Boolean {
        return materialName.endsWith("_PICKAXE") ||
            materialName.endsWith("_SHOVEL") ||
            materialName.endsWith("_HOE") ||
            materialName == "SHEARS" ||
            materialName == "FISHING_ROD" ||
            materialName == "FLINT_AND_STEEL" ||
            materialName == "BRUSH"
    }
}
