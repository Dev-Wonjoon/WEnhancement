package net.wEnhancement.options

enum class ItemType {
    WEAPON,
    ARMOR,
    TOOL,
    ACCESSORY;

    companion object {
        fun parse(value: String): ItemType? {
            return entries.firstOrNull { it.name.equals(value, ignoreCase = true) }
        }
    }
}