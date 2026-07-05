package net.wEnhancement.options

enum class OptionOperation {
    ADD,
    PERCENT;

    companion object {
        fun parse(value: String?): OptionOperation {
            return entries.firstOrNull { it.name.equals(value, ignoreCase = true) } ?: ADD
        }
    }
}