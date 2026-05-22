package com.cipheroverlay.cipher
import javax.inject.Inject
import javax.inject.Singleton
/**
 * Bijective lowercase letter -> symbol map. Every value is unique so decode is unambiguous.
 * Capitals are preserved by encoding the lowercase form and wrapping it in markers
 * so we can restore the original case on decode. Anything that isn't an ASCII letter
 * (digits, spaces, punctuation, emojis, CJK, etc.) is passed through untouched.
 */
@Singleton
class SymbolMapCipher @Inject constructor() : Cipher {
    override val tag = "SYM"
    // Every value here is unique — that's what makes decode reliable.
    private val map: Map<Char, Char> = mapOf(
        'a' to '∂', 'b' to 'β', 'c' to '¢', 'd' to 'δ', 'e' to 'ε',
        'f' to 'ƒ', 'g' to 'γ', 'h' to 'ℏ', 'i' to 'ι', 'j' to 'ʝ',
        'k' to 'κ', 'l' to 'λ', 'm' to 'μ', 'n' to 'η', 'o' to 'ø',
        'p' to 'ρ', 'q' to 'φ', 'r' to 'ʀ', 's' to '§', 't' to '†',
        'u' to 'υ', 'v' to 'ν', 'w' to 'ω', 'x' to 'χ', 'y' to 'ψ',
        'z' to 'ζ'
    )
    private val reverse: Map<Char, Char> = map.entries.associate { (k, v) -> v to k }
    // Markers placed around an encoded symbol that came from an UPPERCASE letter.
    // We use rare unicode brackets so they don't collide with normal text or emojis.
    private val UP_OPEN = '⟦'
    private val UP_CLOSE = '⟧'
    override fun encode(plain: String): String {
        val sb = StringBuilder(plain.length + 8)
        // Iterate by codepoint so we don't split surrogate pairs (emojis etc.)
        var i = 0
        while (i < plain.length) {
            val cp = plain.codePointAt(i)
            val charCount = Character.charCount(cp)
            if (cp in 'A'.code..'Z'.code) {
                val lower = (cp + 32).toChar()
                val mapped = map[lower]
                if (mapped != null) {
                    sb.append(UP_OPEN).append(mapped).append(UP_CLOSE)
                } else {
                    sb.appendCodePoint(cp)
                }
            } else if (cp in 'a'.code..'z'.code) {
                val mapped = map[cp.toChar()]
                if (mapped != null) sb.append(mapped) else sb.appendCodePoint(cp)
            } else {
                // digits, spaces, punctuation, emojis, CJK — pass through
                sb.appendCodePoint(cp)
            }
            i += charCount
        }
        return "‡$tag‡$sb"
    }
    override fun decode(payload: String): Result<String> = runCatching {
        val sb = StringBuilder(payload.length)
        var i = 0
        while (i < payload.length) {
            val cp = payload.codePointAt(i)
            val charCount = Character.charCount(cp)
            val ch = if (charCount == 1) cp.toChar() else null
            if (ch == UP_OPEN) {
                // Look for: UP_OPEN <symbol> UP_CLOSE
                if (i + 2 < payload.length && payload[i + 2] == UP_CLOSE) {
                    val sym = payload[i + 1]
                    val low = reverse[sym]
                    if (low != null) {
                        sb.append(low.uppercaseChar())
                        i += 3
                        continue
                    }
                }
                // Malformed — pass through
                sb.append(ch)
                i += 1
            } else if (ch != null && reverse.containsKey(ch)) {
                sb.append(reverse[ch])
                i += 1
            } else {
                sb.appendCodePoint(cp)
                i += charCount
            }
        }
        sb.toString()
    }
}
