package com.cipheroverlay.overlay
import android.animation.ValueAnimator
import android.content.Context
import android.graphics.*
import android.view.MotionEvent
import android.view.View
import kotlin.math.hypot
import kotlin.math.min
/**
 * Soap-bubble overlay view.
 *
 * Gesture model (NEW):
 *  - Drag (move > threshold) → onDragHover during, onDragRelease on UP
 *    (used for encode-in-place when dropped on a plain editable field)
 *  - Single quick tap → ignored
 *  - Double quick tap → onDoubleTap (decode current screen content, lock scrollable)
 *  - Triple quick tap → onTripleTap (close bubble)
 */
class BubbleView(context: Context) : View(context) {
    var onMove: ((dx: Float, dy: Float) -> Unit)? = null
    var onDragHover: ((screenX: Int, screenY: Int) -> Unit)? = null
    var onDragRelease: ((screenX: Int, screenY: Int) -> Unit)? = null
    var onDoubleTap: ((screenX: Int, screenY: Int) -> Unit)? = null
    var onTripleTap: (() -> Unit)? = null
    private val sizePx = (52 * resources.displayMetrics.density).toInt()
    private val rimPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = 2f
        color = Color.argb(170, 255, 255, 255)
    }
    private val rimInnerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = 1f
        color = Color.argb(80, 200, 220, 255)
    }
    private val bodyPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val highlightPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.argb(220, 255, 255, 255)
    }
    private val secondaryHighlightPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.argb(120, 255, 255, 255)
    }
    private val glowPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private var glow = 0f
    private var glowAnim: ValueAnimator? = null
    private var downX = 0f; private var downY = 0f
    private var lastX = 0f; private var lastY = 0f
    private var moved = false
    // Tap counting
    private var tapCount = 0
    private var lastTapTime = 0L
    private val tapTimeoutMs = 320L
    private var pendingTapX = 0; private var pendingTapY = 0
    private val tapResolveRunnable = Runnable { resolveTaps() }
    init {
        layoutParams = android.view.ViewGroup.LayoutParams(sizePx, sizePx)
    }
    override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
        setMeasuredDimension(sizePx, sizePx)
    }
    override fun onDraw(canvas: Canvas) {
        val w = width.toFloat()
        val h = height.toFloat()
        val cx = w / 2f
        val cy = h / 2f
        val r = min(w, h) / 2f - 4f
        val glowR = r + 6f + glow * 18f
        glowPaint.shader = RadialGradient(
            cx, cy, glowR,
            intArrayOf(
                Color.argb((140 * glow).toInt().coerceIn(20, 200), 130, 180, 255),
                Color.TRANSPARENT
            ),
            floatArrayOf(0.55f, 1f),
            Shader.TileMode.CLAMP
        )
        canvas.drawCircle(cx, cy, glowR, glowPaint)
        bodyPaint.shader = RadialGradient(
            cx - r * 0.25f, cy - r * 0.3f, r * 1.4f,
            intArrayOf(
                Color.argb(70, 255, 255, 255),
                Color.argb(35, 180, 200, 255),
                Color.argb(20, 200, 160, 220),
                Color.argb(10, 255, 255, 255)
            ),
            floatArrayOf(0f, 0.35f, 0.7f, 1f),
            Shader.TileMode.CLAMP
        )
        canvas.drawCircle(cx, cy, r, bodyPaint)
        rimPaint.color = Color.argb((110 + glow * 100).toInt().coerceAtMost(230), 255, 255, 255)
        canvas.drawCircle(cx, cy, r, rimPaint)
        canvas.drawCircle(cx, cy, r - 2.5f, rimInnerPaint)
        canvas.drawCircle(cx - r * 0.38f, cy - r * 0.42f, r * 0.16f, highlightPaint)
        canvas.drawCircle(cx + r * 0.45f, cy + r * 0.5f, r * 0.06f, secondaryHighlightPaint)
    }
    private fun animateGlow(target: Float) {
        glowAnim?.cancel()
        glowAnim = ValueAnimator.ofFloat(glow, target).apply {
            duration = 200
            addUpdateListener { glow = it.animatedValue as Float; invalidate() }
            start()
        }
    }
    private fun resolveTaps() {
        when (tapCount) {
            2 -> onDoubleTap?.invoke(pendingTapX, pendingTapY)
            3 -> onTripleTap?.invoke()
            // 1 tap = ignored
        }
        tapCount = 0
    }
    override fun onTouchEvent(event: MotionEvent): Boolean {
        when (event.action) {
            MotionEvent.ACTION_DOWN -> {
                downX = event.rawX; downY = event.rawY
                lastX = downX; lastY = downY
                moved = false
                animateGlow(1f)
                return true
            }
            MotionEvent.ACTION_MOVE -> {
                val dx = event.rawX - lastX
                val dy = event.rawY - lastY
                if (!moved && hypot((event.rawX - downX).toDouble(), (event.rawY - downY).toDouble()) > 24) {
                    moved = true
                }
                lastX = event.rawX; lastY = event.rawY
                if (moved) {
                    onMove?.invoke(dx, dy)
                    onDragHover?.invoke(event.rawX.toInt(), event.rawY.toInt())
                }
                return true
            }
            MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                animateGlow(0f)
                if (moved) {
                    onDragRelease?.invoke(event.rawX.toInt(), event.rawY.toInt())
                    tapCount = 0
                    removeCallbacks(tapResolveRunnable)
                } else {
                    val now = System.currentTimeMillis()
                    if (now - lastTapTime > tapTimeoutMs) tapCount = 0
                    tapCount++
                    lastTapTime = now
                    pendingTapX = event.rawX.toInt()
                    pendingTapY = event.rawY.toInt()
                    removeCallbacks(tapResolveRunnable)
                    if (tapCount >= 3) {
                        resolveTaps()
                    } else {
                        postDelayed(tapResolveRunnable, tapTimeoutMs)
                    }
                }
                return true
            }
        }
        return super.onTouchEvent(event)
    }
}
