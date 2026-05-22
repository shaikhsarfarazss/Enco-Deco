package com.cipheroverlay.overlay
import android.content.Context
import android.graphics.Color
import android.graphics.drawable.GradientDrawable
import android.widget.FrameLayout
import android.widget.TextView
class TooltipView(context: Context) : FrameLayout(context) {
    private val label = TextView(context).apply {
        setTextColor(Color.WHITE)
        textSize = 14f
        setPadding(32, 24, 32, 24)
        background = GradientDrawable().apply {
            cornerRadius = 24f
            setColor(Color.parseColor("#CC000000"))
        }
    }
    init { addView(label) }
    fun setText(t: String) { label.text = t }
}
