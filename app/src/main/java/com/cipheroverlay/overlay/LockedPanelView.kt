package com.cipheroverlay.overlay

import android.content.Context
import android.content.res.Configuration
import android.graphics.Color
import android.graphics.drawable.GradientDrawable
import android.view.Gravity
import android.view.KeyEvent
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import com.cipheroverlay.accessibility.ChatEntry

/**
 * Locked, scrollable decoded panel rendered as a chat transcript.
 *
 * - Right-aligned green-ish bubbles for messages on the right side of the screen
 *   (in WhatsApp etc., these are messages YOU sent).
 * - Left-aligned gray bubbles for messages on the left (received).
 * - Encoded entries are displayed parsed in-place.
 * - Tap outside or press BACK -> dismiss.
 */
class LockedPanelView(context: Context, private val textSizeSp: Int) : FrameLayout(context) {
    private val container: LinearLayout
    private val scroll: ScrollView
    private val isDark: Boolean
    private val fgColor: Int
    var onDismiss: (() -> Unit)? = null

    init {
        setBackgroundColor(Color.argb(120, 0, 0, 0))
        isClickable = true
        isFocusable = true
        isFocusableInTouchMode = false
        isDark = (resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK) ==
                Configuration.UI_MODE_NIGHT_YES
        val panelBg = if (isDark) Color.parseColor("#F2101010") else Color.parseColor("#F2FFFFFF")
        fgColor = if (isDark) Color.WHITE else Color.BLACK
        val rim = if (isDark) Color.parseColor("#33FFFFFF") else Color.parseColor("#22000000")

        val outer = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            background = GradientDrawable().apply {
                cornerRadius = 32f
                setColor(panelBg)
                setStroke(2, rim)
            }
            val pad = (16 * resources.displayMetrics.density).toInt()
            setPadding(pad, pad, pad, pad)
            isClickable = true
            setOnClickListener { /* swallow taps inside the panel */ }
        }

        val header = TextView(context).apply {
            text = "Decoded - tap outside to close"
            setTextColor(fgColor)
            textSize = 12f
            alpha = 0.65f
            val pad = (4 * resources.displayMetrics.density).toInt()
            setPadding(0, 0, 0, pad * 2)
        }

        scroll = ScrollView(context).apply {
            isFillViewport = false
            isVerticalScrollBarEnabled = true
            isVerticalFadingEdgeEnabled = true
            overScrollMode = OVER_SCROLL_ALWAYS
        }

        container = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
        }

        scroll.addView(container, FrameLayout.LayoutParams(
            FrameLayout.LayoutParams.MATCH_PARENT,
            FrameLayout.LayoutParams.WRAP_CONTENT
        ))

        outer.addView(header, LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT
        ))
        outer.addView(scroll, LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f
        ))

        val maxH = (resources.displayMetrics.heightPixels * 0.75f).toInt()
        val sideMargin = (16 * resources.displayMetrics.density).toInt()
        val lp = FrameLayout.LayoutParams(FrameLayout.LayoutParams.MATCH_PARENT, maxH, Gravity.CENTER).also {
            it.leftMargin = sideMargin; it.rightMargin = sideMargin
        }
        addView(outer, lp)

        setOnClickListener { onDismiss?.invoke() }
    }

    /** Render a list of chat entries with proper left/right alignment. */
    fun setEntries(entries: List<ChatEntry>) {
        container.removeAllViews()
        scroll.post {
            scroll.fullScroll(ScrollView.FOCUS_DOWN)
        }
        if (entries.isEmpty()) {
            val empty = TextView(context).apply {
                text = "Nothing to show."
                setTextColor(fgColor)
                textSize = textSizeSp.toFloat()
                alpha = 0.7f
            }
            container.addView(empty)
            return
        }
        val verticalGap = (6 * resources.displayMetrics.density).toInt()
        for (entry in entries) {
            val row = LinearLayout(context).apply {
                orientation = LinearLayout.HORIZONTAL
                layoutParams = LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT
                ).also {
                    it.topMargin = verticalGap
                    it.bottomMargin = verticalGap
                }
                gravity = if (entry.isFromRight) Gravity.END else Gravity.START
            }
            row.addView(makeBubble(entry))
            container.addView(row)
        }
    }

    /** Single-string fallback when caller doesn't have structured entries. */
    fun setText(t: String) {
        container.removeAllViews()
        scroll.post {
            scroll.fullScroll(ScrollView.FOCUS_DOWN)
        }
        val tv = TextView(context).apply {
            text = t
            setTextColor(fgColor)
            textSize = textSizeSp.toFloat()
            setTextIsSelectable(true)
            setLineSpacing(0f, 1.2f)
        }
        container.addView(tv)
    }

    private fun makeBubble(entry: ChatEntry): TextView {
        val sentBg = if (isDark) Color.parseColor("#FF005C4B") else Color.parseColor("#FFD9FDD3")
        val recvBg = if (isDark) Color.parseColor("#FF202C33") else Color.parseColor("#FFF0F0F0")
        val sentFg = if (isDark) Color.WHITE else Color.parseColor("#FF111B21")
        val recvFg = if (isDark) Color.WHITE else Color.parseColor("#FF111B21")

        val bubble = TextView(context).apply {
            val display = entry.text
            text = display
            setTextColor(if (entry.isFromRight) sentFg else recvFg)
            textSize = textSizeSp.toFloat()
            setTextIsSelectable(true)
            setLineSpacing(0f, 1.15f)
            val padH = (14 * resources.displayMetrics.density).toInt()
            val padV = (10 * resources.displayMetrics.density).toInt()
            setPadding(padH, padV, padH, padV)
            background = GradientDrawable().apply {
                cornerRadius = 28f
                setColor(if (entry.isFromRight) sentBg else recvBg)
            }
        }
        // Cap bubble width to ~78% of panel.
        val maxW = (resources.displayMetrics.widthPixels * 0.78f).toInt()
        bubble.maxWidth = maxW
        return bubble
    }

    override fun dispatchKeyEventPreIme(event: KeyEvent): Boolean {
        if (event.keyCode == KeyEvent.KEYCODE_BACK && event.action == KeyEvent.ACTION_UP) {
            onDismiss?.invoke()
            return true
        }
        return super.dispatchKeyEventPreIme(event)
    }
}
