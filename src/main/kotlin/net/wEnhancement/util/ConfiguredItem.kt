package net.wEnhancement.util

data class HeadDefinition(
    val type: HeadType,
    val value: String
)

enum class HeadType {
    TEXTURE,
    PLAYER;

    companion object {
        fun parse(value: String?): HeadType? {
            if(value == null) return null
            return entries.firstOrNull { it.name.equals(value, ignoreCase = true) }
        }
    }
}

data class ConfiguredItem(
    val material: String,
    val name: String?,
    val lore: List<String>,
    val customModelData: Int?,
    val head: HeadDefinition?
)
