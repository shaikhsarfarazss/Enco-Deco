package com.cipheroverlay.settings
import android.content.Context
import android.content.SharedPreferences
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton
@Singleton
class SettingsStore @Inject constructor(@ApplicationContext ctx: Context) {
    private val prefs: SharedPreferences =
        ctx.getSharedPreferences("s2_settings", Context.MODE_PRIVATE)
    var idleTimeoutMinutes: Int
        get() = prefs.getInt(KEY_IDLE, 10)
        set(v) { prefs.edit().putInt(KEY_IDLE, v).apply() }
    var defaultCipher: String
        get() = prefs.getString(KEY_CIPHER, "B64") ?: "B64"
        set(v) { prefs.edit().putString(KEY_CIPHER, v).apply() }
    var hapticsEnabled: Boolean
        get() = prefs.getBoolean(KEY_HAPTICS, true)
        set(v) { prefs.edit().putBoolean(KEY_HAPTICS, v).apply() }
    var decodedTextSizeSp: Int
        get() = prefs.getInt(KEY_TEXT_SIZE, 22)
        set(v) { prefs.edit().putInt(KEY_TEXT_SIZE, v).apply() }
    companion object {
        private const val KEY_IDLE = "idle_minutes"
        private const val KEY_CIPHER = "default_cipher"
        private const val KEY_HAPTICS = "haptics_on"
        private const val KEY_TEXT_SIZE = "decoded_text_size_sp"
    }
}
