package net.wEnhancement.cube

enum class CubeBehavior {
    REROLL,
    CHOOSE_OLD_OR_NEW,
    LOCKED_LINE_REROLL;

    companion object {
        fun parse(value: String?): CubeBehavior? {
            if(value == null) return null

            return entries.firstOrNull {
                it.name.equals(value, ignoreCase = true)
            }
        }
    }
}