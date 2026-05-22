package com.cipheroverlay.cipher
import android.util.Base64
import javax.inject.Inject
import javax.inject.Singleton
@Singleton
class Base64Cipher @Inject constructor() : Cipher {
    override val tag = "B64"
    override fun encode(plain: String): String {
        val payload = Base64.encodeToString(
            plain.toByteArray(Charsets.UTF_8),
            Base64.NO_WRAP or Base64.URL_SAFE
        )
        return "‡$tag‡$payload"
    }
    override fun decode(payload: String): Result<String> = runCatching {
        val bytes = Base64.decode(payload, Base64.NO_WRAP or Base64.URL_SAFE)
        String(bytes, Charsets.UTF_8)
    }
}
