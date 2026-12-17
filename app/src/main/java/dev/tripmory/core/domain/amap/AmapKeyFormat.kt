package dev.tripmory.core.domain.amap

/**
 * High德 Android SDK keys are 32 hexadecimal characters. Keep validation
 * central so the settings page can reject malformed input before storing it.
 */
object AmapKeyFormat {
    private val KEY_PATTERN = Regex("^[0-9a-fA-F]{32}$")

    fun isValid(raw: String): Boolean = KEY_PATTERN.matches(raw.trim())
}
