package com.cipheroverlay.intelligence
import javax.inject.Inject
import javax.inject.Singleton
@Singleton
class PrefixParser @Inject constructor() {
    // Format: ‡TAG‡payload
    private val regex = Regex("‡([A-Z0-9]{2,8})‡(.+)", RegexOption.DOT_MATCHES_ALL)
    fun parse(text: String): PrefixMatch? {
        val trimmed = text.trim()
        val match = regex.matchEntire(trimmed) ?: return null
        return PrefixMatch(tag = match.groupValues[1], payload = match.groupValues[2])
    }
    fun hasPrefix(text: String): Boolean = parse(text) != null
}
