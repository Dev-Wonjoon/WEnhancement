package net.wEnhancement.potential

enum class PotentialGrade {
    RARE,
    EPIC,
    UNIQUE,
    LEGENDARY;

    companion object {
        fun parse(value: String?): PotentialGrade? {
            if(value == null) return null
            return entries.firstOrNull { it.name.equals(value, ignoreCase = true) }
        }
    }
}