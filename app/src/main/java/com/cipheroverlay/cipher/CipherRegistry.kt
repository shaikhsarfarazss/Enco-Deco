package com.cipheroverlay.cipher
import com.cipheroverlay.settings.SettingsStore
import javax.inject.Inject
import javax.inject.Singleton
@Singleton
class CipherRegistry @Inject constructor(
    private val base64: Base64Cipher,
    private val symbol: SymbolMapCipher,
    private val settings: SettingsStore
) {
    private val byTag = listOf(base64, symbol).associateBy { it.tag }
    fun resolve(tag: String): Cipher? = byTag[tag]
    fun default(): Cipher = byTag[settings.defaultCipher] ?: base64
}
