package com.cipheroverlay.domain
import com.cipheroverlay.cipher.CipherRegistry
import com.cipheroverlay.intelligence.ResolvedAction
import javax.inject.Inject
import javax.inject.Singleton
sealed class RouterOutput {
    data class WriteBack(val text: String) : RouterOutput()
    data class ShowCenterPreview(val text: String) : RouterOutput()
    data class Toast(val message: String) : RouterOutput()
    data object Nothing : RouterOutput()
}
@Singleton
class ActionRouter @Inject constructor(
    private val registry: CipherRegistry
) {
    fun route(action: ResolvedAction): RouterOutput = when (action) {
        is ResolvedAction.EncodeInPlace -> {
            val cipher = registry.default()
            RouterOutput.WriteBack(cipher.encode(action.plaintext))
        }
        is ResolvedAction.PreviewDecode -> {
            val cipher = registry.resolve(action.cipherTag)
                ?: return RouterOutput.Toast("Unknown cipher")
            cipher.decode(action.payload).fold(
                onSuccess = { RouterOutput.ShowCenterPreview(it) },
                onFailure = { RouterOutput.Toast("Decode failed") }
            )
        }
        ResolvedAction.NotEncrypted -> RouterOutput.Nothing
        ResolvedAction.UnknownCipher -> RouterOutput.Toast("⚠ Unknown cipher")
        ResolvedAction.NoOp -> RouterOutput.Nothing
    }
}
