package com.cipheroverlay.accessibility

import android.content.Context
import android.graphics.Rect
import android.util.DisplayMetrics
import android.view.WindowManager
import android.view.accessibility.AccessibilityNodeInfo
import com.cipheroverlay.cipher.CipherRegistry
import com.cipheroverlay.intelligence.PrefixParser
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton

/**
 * One conversation entry as displayed in the locked panel.
 *
 * @param text       Final text to render (decoded if it was encoded, otherwise raw).
 * @param wasEncoded Whether this entry was originally an SA² ciphertext.
 * @param isFromRight True if the source bubble is on the right side of the screen
 *                    (in WhatsApp/most chat apps that means "sent by me").
 * @param topY        Vertical position on screen, used for ordering.
 */
data class ChatEntry(
    val text: String,
    val wasEncoded: Boolean,
    val isFromRight: Boolean,
    val topY: Int
)

@Singleton
class ScreenScraper @Inject constructor(
    @ApplicationContext private val ctx: Context,
    private val parser: PrefixParser,
    private val registry: CipherRegistry
) {
    /**
     * Returns chat-style entries for every visible text node on screen,
     * with encoded ones decoded in place. Returns null if nothing useful was found.
     */
    fun scrapeChat(root: AccessibilityNodeInfo?): List<ChatEntry>? {
        if (root == null) return null
        val screenW = screenWidthPx()
        val screenH = screenHeightPx()
        val midX = screenW / 2
        val out = mutableListOf<ChatEntry>()
        walk(root, midX, screenW, screenH, out)
        if (out.isEmpty()) return null

        // Top-to-bottom order, deduplicate consecutive identical entries.
        val sorted = out.sortedBy { it.topY }
        val deduped = mutableListOf<ChatEntry>()
        for (e in sorted) {
            val last = deduped.lastOrNull()
            if (last == null || last.text != e.text || last.isFromRight != e.isFromRight) {
                deduped.add(e)
            }
        }
        return deduped
    }

    /** Backwards-compatible plain-text concatenation (used by voice "decode"). */
    fun decodeAllVisibleEncoded(root: AccessibilityNodeInfo?): String? {
        val list = scrapeChat(root) ?: return null
        val encodedOnly = list.filter { it.wasEncoded }
        if (encodedOnly.isEmpty()) return null
        return encodedOnly.joinToString("\n\n") { it.text }
    }

    private fun walk(
        node: AccessibilityNodeInfo,
        midX: Int,
        screenW: Int,
        screenH: Int,
        out: MutableList<ChatEntry>
    ) {
        val raw = node.text?.toString().orEmpty()
        val rect = Rect()
        node.getBoundsInScreen(rect)

        if (raw.isNotBlank() && rect.width() > 0 && rect.height() > 0 && shouldKeep(node, raw, rect, screenH)) {
            val centerX = (rect.left + rect.right) / 2
            val isFromRight = centerX > midX
            val match = parser.parse(raw)
            if (match != null) {
                val cipher = registry.resolve(match.tag)
                val decoded = cipher?.decode(match.payload)?.getOrNull()
                if (decoded != null) {
                    out.add(ChatEntry(decoded, wasEncoded = true, isFromRight = isFromRight, topY = rect.top))
                } else {
                    out.add(ChatEntry(raw, wasEncoded = false, isFromRight = isFromRight, topY = rect.top))
                }
            } else {
                out.add(ChatEntry(raw, wasEncoded = false, isFromRight = isFromRight, topY = rect.top))
            }
        }
        for (i in 0 until node.childCount) {
            val child = node.getChild(i) ?: continue
            walk(child, midX, screenW, screenH, out)
        }
    }

    /**
     * Heuristic: keep nodes that look like message content. We avoid pulling in every
     * single label by skipping nodes that are clickable buttons with very short text
     * (likely toolbar items) unless they contain the cipher prefix.
     */
    private fun shouldKeep(node: AccessibilityNodeInfo, text: String, rect: Rect, screenH: Int): Boolean {
        if (text.length < 1) return false
        
        // Exclude top 12% of screen to remove contact name / user name / status toolbar
        if (rect.bottom < screenH * 0.12) {
            return false
        }
        
        // Exclude timestamps and dates
        if (isTimestamp(text)) {
            return false
        }
        
        // Exclude inputs, search fields, or text from the message typing bar
        if (node.isEditable || node.className?.toString()?.contains("EditText", ignoreCase = true) == true) {
            return false
        }
        
        val viewId = node.viewIdResourceName?.lowercase() ?: ""
        if (viewId.contains("entry") || 
            viewId.contains("input") || 
            viewId.contains("search") || 
            viewId.contains("message_box") ||
            viewId.contains("conversation_contact_name") ||
            viewId.contains("chat_title") ||
            viewId.contains("action_bar_title") ||
            viewId.contains("toolbar_title") ||
            viewId.contains("contact_name") ||
            viewId.contains("chat_name") ||
            viewId.contains("user_name")) {
            return false
        }

        // Exclude default placeholder/hint text
        if (isExcludedText(text)) {
            return false
        }

        // Always keep encoded text
        if (parser.hasPrefix(text)) return true

        // Skip obvious chrome/media tags
        val cls = node.className?.toString().orEmpty()
        if (cls.contains("Button", ignoreCase = true) && text.length < 16) return false
        if (cls.contains("ImageView", ignoreCase = true)) return false
        
        return true
    }

    private fun isTimestamp(text: String): Boolean {
        val trimmed = text.trim()
        val timeRegex = Regex("^\\b\\d{1,2}:\\d{2}(\\s*[aApP][mM])?\\b$")
        val dayRegex = Regex("^(?i)(yesterday|today)$")
        val dateRegex = Regex("^\\b\\d{1,4}[/\\-]\\d{1,2}[/\\-]\\d{2,4}\\b$")
        val monthDateRegex = Regex("^\\b(Jan|Feb|Mar|Apr|May|Jun|Jul|Aug|Sep|Oct|Nov|Dec)[a-z]* \\d{1,2}(, \\d{4})?\\b$", RegexOption.IGNORE_CASE)
        val dateMonthRegex = Regex("^\\b\\d{1,2} (Jan|Feb|Mar|Apr|May|Jun|Jul|Aug|Sep|Oct|Nov|Dec)[a-z]*( \\d{4})?\\b$", RegexOption.IGNORE_CASE)

        return timeRegex.matches(trimmed) || 
               dayRegex.matches(trimmed) || 
               dateRegex.matches(trimmed) ||
               monthDateRegex.matches(trimmed) ||
               dateMonthRegex.matches(trimmed)
    }

    private fun isExcludedText(text: String): Boolean {
        val trimmed = text.trim().lowercase()
        return trimmed == "message" || 
               trimmed == "type a message" || 
               trimmed == "search" || 
               trimmed == "search..." || 
               trimmed == "type a message..." ||
               trimmed == "type message"
    }

    private fun screenWidthPx(): Int {
        return runCatching {
            val wm = ctx.getSystemService(Context.WINDOW_SERVICE) as WindowManager
            val dm = DisplayMetrics()
            @Suppress("DEPRECATION")
            wm.defaultDisplay.getMetrics(dm)
            dm.widthPixels
        }.getOrDefault(1080)
    }

    private fun screenHeightPx(): Int {
        return runCatching {
            val wm = ctx.getSystemService(Context.WINDOW_SERVICE) as WindowManager
            val dm = DisplayMetrics()
            @Suppress("DEPRECATION")
            wm.defaultDisplay.getMetrics(dm)
            dm.heightPixels
        }.getOrDefault(2200)
    }
}
