package com.cipheroverlay.intelligence
import com.cipheroverlay.cipher.CipherRegistry
import javax.inject.Inject
import javax.inject.Singleton
@Singleton
class SmartModeResolver @Inject constructor(
    private val parser: PrefixParser,
    private val registry: CipherRegistry
) {
    fun resolve(node: NodeSnapshot, gesture: Gesture): ResolvedAction {
        if (node.text.isBlank()) return ResolvedAction.NoOp
        val match = parser.parse(node.text)
        return when (gesture) {
            // While hovering during a drag — only preview decoding of encoded text.
            Gesture.DRAG_HOVER -> when {
                match != null && registry.resolve(match.tag) != null ->
                    ResolvedAction.PreviewDecode(match.tag, match.payload)
                match != null -> ResolvedAction.UnknownCipher
                else -> ResolvedAction.NoOp
            }
            // On release — if it was plain editable text, encode it in place.
            Gesture.DRAG_RELEASE -> when {
                node.isEditable && match == null ->
                    ResolvedAction.EncodeInPlace(node.text)
                !node.isEditable && match == null -> ResolvedAction.NotEncrypted
                else -> ResolvedAction.NoOp
            }
        }
    }
}
