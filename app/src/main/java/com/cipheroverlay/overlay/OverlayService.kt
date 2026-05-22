package com.cipheroverlay.overlay

import android.app.*
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.graphics.PixelFormat
import android.os.Build
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.view.Gravity
import android.view.WindowManager
import android.widget.Toast
import androidx.core.app.NotificationCompat
import com.cipheroverlay.accessibility.ChatEntry
import com.cipheroverlay.accessibility.CipherAccessibilityService
import com.cipheroverlay.accessibility.ScreenScraper
import com.cipheroverlay.domain.ActionRouter
import com.cipheroverlay.domain.RouterOutput
import com.cipheroverlay.intelligence.Gesture
import com.cipheroverlay.intelligence.SmartModeResolver
import com.cipheroverlay.settings.SettingsStore

import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject

@AndroidEntryPoint
class OverlayService : Service() {
    @Inject lateinit var resolver: SmartModeResolver
    @Inject lateinit var router: ActionRouter
    @Inject lateinit var settings: SettingsStore
    @Inject lateinit var scraper: ScreenScraper


    
    private val systemDialogsReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            if (intent?.action == Intent.ACTION_CLOSE_SYSTEM_DIALOGS) {
                hideLockedPanel()
            }
        }
    }

    private lateinit var wm: WindowManager
    private lateinit var bubble: BubbleView
    private lateinit var bubbleParams: WindowManager.LayoutParams
    private var preview: CenterPreviewView? = null
    private var lockedPanel: LockedPanelView? = null

    private val mainHandler = Handler(Looper.getMainLooper())

    private val idleRunnable = Runnable {
        toast("S² hidden after inactivity")
        stopSelf()
    }

    private val lockedPanelTimeout = Runnable { hideLockedPanel() }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        startForeground(NOTIF_ID, buildNotification())
        wm = getSystemService(WINDOW_SERVICE) as WindowManager
        addBubble()
        scheduleIdleTimeout()

        val filter = IntentFilter(Intent.ACTION_CLOSE_SYSTEM_DIALOGS)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            registerReceiver(systemDialogsReceiver, filter, Context.RECEIVER_EXPORTED)
        } else {
            registerReceiver(systemDialogsReceiver, filter)
        }

    }

    private fun addBubble() {
        bubble = BubbleView(this)
        bubbleParams = WindowManager.LayoutParams(
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.WRAP_CONTENT,
            overlayType(),
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                    WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.TOP or Gravity.START
            x = 80; y = 400
        }
        bubble.onMove = { dx, dy ->
            bubbleParams.x += dx.toInt()
            bubbleParams.y += dy.toInt()
            wm.updateViewLayout(bubble, bubbleParams)
            resetIdleTimer()
        }
        bubble.onDragHover = { x, y -> handleHover(x, y) }
        bubble.onDragRelease = { x, y -> handleRelease(x, y) }
        bubble.onDoubleTap = { _, _ -> decodeWholeScreenAndLock() }
        bubble.onTripleTap = { stopSelf() }
        wm.addView(bubble, bubbleParams)
    }

    private fun handleHover(x: Int, y: Int) {
        resetIdleTimer()
        val svc = CipherAccessibilityService.instance ?: return
        val node = svc.inspectAt(x, y) ?: run { removePreview(); return }
        val action = resolver.resolve(node, Gesture.DRAG_HOVER)
        when (val out = router.route(action)) {
            is RouterOutput.ShowCenterPreview -> showPreview(out.text)
            else -> removePreview()
        }
    }

    private fun handleRelease(x: Int, y: Int) {
        resetIdleTimer()
        removePreview()
        val svc = CipherAccessibilityService.instance
        if (svc == null) {
            toast("Enable Accessibility Service")
            return
        }
        val node = svc.inspectAt(x, y) ?: return
        val action = resolver.resolve(node, Gesture.DRAG_RELEASE)
        when (val out = router.route(action)) {
            is RouterOutput.WriteBack -> {
                if (svc.writeBack(out.text)) hapticTick() else toast("Write failed")
            }
            is RouterOutput.Toast -> toast(out.message)
            else -> Unit
        }
    }

    private fun decodeWholeScreenAndLock() {
        resetIdleTimer()
        val svc = CipherAccessibilityService.instance
        if (svc == null) {
            toast("Enable Accessibility Service")
            return
        }
        val entries = scraper.scrapeChat(svc.activeWindowRoot())
        if (entries.isNullOrEmpty()) {
            toast("No text found on screen")
            return
        }
        showLockedPanel(entries)
    }

    private fun showPreview(text: String) {
        if (preview == null) {
            val v = CenterPreviewView(this, settings.decodedTextSizeSp)
            val params = WindowManager.LayoutParams(
                WindowManager.LayoutParams.MATCH_PARENT,
                WindowManager.LayoutParams.WRAP_CONTENT,
                overlayType(),
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                        WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE or
                        WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS or
                        WindowManager.LayoutParams.FLAG_SECURE,
                PixelFormat.TRANSLUCENT
            ).apply { gravity = Gravity.CENTER }
            wm.addView(v, params)
            preview = v
        }
        preview?.setText(text)
    }

    private fun removePreview() {
        preview?.let { runCatching { wm.removeView(it) } }
        preview = null
    }

    private fun showLockedPanel(entries: List<ChatEntry>) {
        hideLockedPanel()
        val v = LockedPanelView(this, settings.decodedTextSizeSp)
        v.setEntries(entries)
        v.onDismiss = { hideLockedPanel() }
        val params = WindowManager.LayoutParams(
            WindowManager.LayoutParams.MATCH_PARENT,
            WindowManager.LayoutParams.MATCH_PARENT,
            overlayType(),
            WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN or
                    WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS or
                    WindowManager.LayoutParams.FLAG_DIM_BEHIND or
                    WindowManager.LayoutParams.FLAG_SECURE or
                    WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE ,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.CENTER
            dimAmount = 0.35f
        }
        wm.addView(v, params)
        lockedPanel = v
        hapticTick()

        // Auto-dismiss after 3 minutes
        mainHandler.removeCallbacks(lockedPanelTimeout)
        mainHandler.postDelayed(lockedPanelTimeout, LOCKED_PANEL_TIMEOUT_MS)
    }

    private fun hideLockedPanel() {
        mainHandler.removeCallbacks(lockedPanelTimeout)
        lockedPanel?.let { runCatching { wm.removeView(it) } }
        lockedPanel = null
    }

    private fun scheduleIdleTimeout() {
        val ms = settings.idleTimeoutMinutes.coerceAtLeast(1) * 60_000L
        mainHandler.postDelayed(idleRunnable, ms)
    }

    private fun resetIdleTimer() {
        mainHandler.removeCallbacks(idleRunnable)
        scheduleIdleTimeout()
    }

    private fun hapticTick() {
        if (!settings.hapticsEnabled) return
        runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                val mgr = getSystemService(VIBRATOR_MANAGER_SERVICE) as VibratorManager
                mgr.defaultVibrator.vibrate(VibrationEffect.createOneShot(20, 80))
            } else {
                @Suppress("DEPRECATION")
                val v = getSystemService(VIBRATOR_SERVICE) as Vibrator
                @Suppress("DEPRECATION")
                v.vibrate(20)
            }
        }
    }

    private fun toast(msg: String) =
        Toast.makeText(this, msg, Toast.LENGTH_SHORT).show()

    private fun overlayType(): Int =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O)
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
        else
            @Suppress("DEPRECATION")
            WindowManager.LayoutParams.TYPE_PHONE

    override fun onDestroy() {
        mainHandler.removeCallbacksAndMessages(null)

        removePreview()
        hideLockedPanel()
        runCatching { wm.removeView(bubble) }
        runCatching { unregisterReceiver(systemDialogsReceiver) }
        super.onDestroy()
    }

    override fun onTaskRemoved(rootIntent: Intent?) {
        super.onTaskRemoved(rootIntent)
        runCatching { stopForeground(STOP_FOREGROUND_REMOVE) }
        stopSelf()
        mainHandler.postDelayed({
            android.os.Process.killProcess(android.os.Process.myPid())
        }, 150)
    }

    private fun buildNotification(): Notification {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val ch = NotificationChannel(CHANNEL, "S² Overlay", NotificationManager.IMPORTANCE_LOW)
            (getSystemService(NOTIFICATION_SERVICE) as NotificationManager).createNotificationChannel(ch)
        }
        val stopIntent = Intent(this, OverlayService::class.java).apply { action = ACTION_STOP }
        val stopPi = PendingIntent.getService(
            this, 0, stopIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        return NotificationCompat.Builder(this, CHANNEL)
            .setContentTitle("S² is active")
            .setContentText("Drag to encrypt • Double-tap bubble to decode • Triple-tap to close")
            .setSmallIcon(android.R.drawable.ic_lock_idle_lock)
            .setOngoing(true)
            .addAction(0, "Stop", stopPi)
            .build()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == ACTION_STOP) {
            stopSelf()
            return START_NOT_STICKY
        }
        return START_NOT_STICKY
    }

    companion object {
        private const val CHANNEL = "s2_overlay_channel"
        private const val NOTIF_ID = 1001
        private const val ACTION_STOP = "com.cipheroverlay.STOP"
        private const val LOCKED_PANEL_TIMEOUT_MS = 3 * 60_000L  // 3 minutes

        fun start(ctx: Context) {
            val i = Intent(ctx, OverlayService::class.java)
            ctx.startForegroundService(i)
        }

        fun stop(ctx: Context) {
            ctx.stopService(Intent(ctx, OverlayService::class.java))
        }
    }
}
