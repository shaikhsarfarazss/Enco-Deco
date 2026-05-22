package com.cipheroverlay.overlay
import android.content.Context
import android.content.res.Configuration
import android.graphics.Color
import android.graphics.drawable.GradientDrawable
import android.view.Gravity
import android.widget.FrameLayout
import android.widget.TextView
class CenterPreviewView(context: Context, textSizeSp: Int) : FrameLayout(context) {
    private val label: TextView
    init {
        val isDark = (resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK) ==
                Configuration.UI_MODE_NIGHT_YES
        val bgColor = if (isDark) Color.parseColor("#F2000000") else Color.parseColor("#F2FFFFFF")
        val fgColor = if (isDark) Color.WHITE else Color.BLACK
        val rim = if (isDark) Color.parseColor("#33FFFFFF") else Color.parseColor("#22000000")
        label = TextView(context).apply {
            textSize = textSizeSp.toFloat()
            setTextColor(fgColor)
            setPadding(48, 36, 48, 36)
            gravity = Gravity.CENTER
            background = GradientDrawable().apply {
                cornerRadius = 32f
                setColor(bgColor)
                setStroke(2, rim)
            }
        }
        addView(label, LayoutParams(LayoutParams.WRAP_CONTENT, LayoutParams.WRAP_CONTENT, Gravity.CENTER))
    }
    fun setText(t: String) { label.text = t }
}
