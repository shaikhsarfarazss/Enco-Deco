package com.cipheroverlay.intelligence
import android.graphics.Rect
import com.cipheroverlay.cipher.Base64Cipher
import com.cipheroverlay.cipher.CipherRegistry
import com.cipheroverlay.cipher.SymbolMapCipher
import com.cipheroverlay.settings.SettingsStore
import com.google.common.truth.Truth.assertThat
import io.mockk.every
import io.mockk.mockk
import org.junit.Test
class SmartModeResolverTest {
    private val settings = mockk<SettingsStore>().also {
        every { it.defaultCipher } returns "B64"
    }
    private val parser = PrefixParser()
    private val registry = CipherRegistry(Base64Cipher(), SymbolMapCipher(), settings)
    private val resolver = SmartModeResolver(parser, registry)
    private fun node(text: String, editable: Boolean) =
        NodeSnapshot(text, editable, "x", Rect(), 0)
    @Test fun `editable plain + release = encode`() {
        val r = resolver.resolve(node("hello", true), Gesture.DRAG_RELEASE)
        assertThat(r).isInstanceOf(ResolvedAction.EncodeInPlace::class.java)
    }
    @Test fun `encrypted + hover = preview decode`() {
        val r = resolver.resolve(node("‡B64‡aGVsbG8", false), Gesture.DRAG_HOVER)
        assertThat(r).isInstanceOf(ResolvedAction.PreviewDecode::class.java)
    }
    @Test fun `encrypted + release = noop (no re-encode of already encoded)`() {
        val r = resolver.resolve(node("‡B64‡aGVsbG8", true), Gesture.DRAG_RELEASE)
        assertThat(r).isEqualTo(ResolvedAction.NoOp)
    }
    @Test fun `unknown cipher tag during hover`() {
        val r = resolver.resolve(node("‡XYZ‡abc", false), Gesture.DRAG_HOVER)
        assertThat(r).isEqualTo(ResolvedAction.UnknownCipher)
    }
    @Test fun `readonly plain + release = not encrypted`() {
        val r = resolver.resolve(node("hi mom", false), Gesture.DRAG_RELEASE)
        assertThat(r).isEqualTo(ResolvedAction.NotEncrypted)
    }
}
