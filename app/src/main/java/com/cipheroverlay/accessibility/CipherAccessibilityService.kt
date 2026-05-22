package com.cipheroverlay.accessibility

import android.accessibilityservice.AccessibilityService
import android.os.Bundle
import android.util.Log
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityNodeInfo
import com.cipheroverlay.cipher.CipherRegistry
import com.cipheroverlay.intelligence.NodeSnapshot
import com.cipheroverlay.intelligence.PrefixParser

import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject

@AndroidEntryPoint
class CipherAccessibilityService : AccessibilityService() {

    @Inject lateinit var registry: CipherRegistry
    @Inject lateinit var parser: PrefixParser

    override fun onServiceConnected() {
        super.onServiceConnected()
        instance = this
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        // No-op
    }

    override fun onInterrupt() {}

    override fun onDestroy() {
        instance = null
        super.onDestroy()
    }

    fun inspectAt(x: Int, y: Int): NodeSnapshot? {
        val root = rootInActiveWindow ?: return null
        val node = NodeInspector.findNodeAt(root, x, y) ?: return null
        return NodeInspector.snapshot(node).also { lastTargetNode = node }
    }

    fun writeBack(text: String): Boolean {
        val target = lastTargetNode ?: return false
        return NodeInspector.writeText(target, text)
    }

    fun activeWindowRoot(): AccessibilityNodeInfo? = rootInActiveWindow

    private var lastTargetNode: AccessibilityNodeInfo? = null

    // ------------------------------------------------------------------
    
    companion object {
        @Volatile var instance: CipherAccessibilityService? = null
            private set
    }
}
