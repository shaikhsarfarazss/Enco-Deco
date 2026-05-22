package com.cipheroverlay.accessibility

import android.graphics.Rect
import android.view.accessibility.AccessibilityNodeInfo
import com.cipheroverlay.intelligence.NodeSnapshot

object NodeInspector {
    /** Find the deepest text-bearing node whose bounds contain the point. */
    fun findNodeAt(root: AccessibilityNodeInfo?, x: Int, y: Int): AccessibilityNodeInfo? {
        val exact = findNodeAtExact(root, x, y)
        if (exact != null) return exact

        // Search with radial/grid offsets to make gestures omni-directional and robust
        val offsets = listOf(
            -15 to 0, 15 to 0, 0 to -15, 0 to 15,
            -30 to 0, 30 to 0, 0 to -30, 0 to 30,
            -20 to -20, 20 to -20, -20 to 20, 20 to 20,
            -45 to 0, 45 to 0, 0 to -45, 0 to 45
        )
        for ((dx, dy) in offsets) {
            val hit = findNodeAtExact(root, x + dx, y + dy)
            if (hit != null) return hit
        }
        return null
    }

    private fun findNodeAtExact(root: AccessibilityNodeInfo?, x: Int, y: Int): AccessibilityNodeInfo? {
        if (root == null) return null
        val bounds = Rect()
        root.getBoundsInScreen(bounds)
        if (!bounds.contains(x, y)) return null
        
        // DFS into children for a more specific hit
        for (i in 0 until root.childCount) {
            val child = root.getChild(i) ?: continue
            val hit = findNodeAtExact(child, x, y)
            if (hit != null) return hit
        }
        // Only return this node if it carries text or is editable
        return if (!root.text.isNullOrEmpty() || root.isEditable) root else null
    }

    fun snapshot(node: AccessibilityNodeInfo): NodeSnapshot {
        val rect = Rect().also { node.getBoundsInScreen(it) }
        return NodeSnapshot(
            text = node.text?.toString().orEmpty(),
            isEditable = node.isEditable,
            packageName = node.packageName?.toString().orEmpty(),
            bounds = rect,
            nodeId = node.hashCode()
        )
    }

    fun writeText(node: AccessibilityNodeInfo, text: String): Boolean {
        val args = android.os.Bundle().apply {
            putCharSequence(
                AccessibilityNodeInfo.ACTION_ARGUMENT_SET_TEXT_CHARSEQUENCE,
                text
            )
        }
        return node.performAction(AccessibilityNodeInfo.ACTION_SET_TEXT, args)
    }
}
