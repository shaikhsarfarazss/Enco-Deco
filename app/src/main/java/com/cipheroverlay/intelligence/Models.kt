package com.cipheroverlay.intelligence
import android.graphics.Rect
data class NodeSnapshot(
    val text: String,
    val isEditable: Boolean,
    val packageName: String,
    val bounds: Rect,
    val nodeId: Int
)
enum class Gesture {
    /** Finger released after a drag — finalize encode/decode in place. */
    DRAG_RELEASE,
    /** Finger is currently hovering over a node during a drag — preview decode if applicable. */
    DRAG_HOVER
}
sealed class ResolvedAction {
    data class EncodeInPlace(val plaintext: String) : ResolvedAction()
    data class PreviewDecode(val cipherTag: String, val payload: String) : ResolvedAction()
    data object NotEncrypted : ResolvedAction()
    data object UnknownCipher : ResolvedAction()
    data object NoOp : ResolvedAction()
}
data class PrefixMatch(val tag: String, val payload: String)
