package com.cipheroverlay.cipher
import com.google.common.truth.Truth.assertThat
import org.junit.Test
class SymbolMapCipherTest {
    private val c = SymbolMapCipher()
    @Test fun `roundtrip preserves case`() {
        val original = "Hello World"
        val enc = c.encode(original)
        val payload = enc.removePrefix("‡SYM‡")
        val dec = c.decode(payload).getOrThrow()
        assertThat(dec).isEqualTo(original)
    }
    @Test fun `emoji and punctuation pass through`() {
        val original = "Hi 👋, it's 100% fine!"
        val enc = c.encode(original)
        val payload = enc.removePrefix("‡SYM‡")
        val dec = c.decode(payload).getOrThrow()
        assertThat(dec).isEqualTo(original)
    }
    @Test fun `h and n decode distinctly`() {
        val original = "hen"
        val enc = c.encode(original).removePrefix("‡SYM‡")
        val dec = c.decode(enc).getOrThrow()
        assertThat(dec).isEqualTo("hen")
    }
    @Test fun `mixed case roundtrip`() {
        val original = "AbCdEfG xYz"
        val enc = c.encode(original).removePrefix("‡SYM‡")
        val dec = c.decode(enc).getOrThrow()
        assertThat(dec).isEqualTo(original)
    }
}
