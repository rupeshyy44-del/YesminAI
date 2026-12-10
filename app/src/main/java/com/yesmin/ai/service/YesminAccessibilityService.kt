package com.yesmin.ai.service

import android.accessibilityservice.AccessibilityService
import android.accessibilityservice.GestureDescription
import android.graphics.Path
import android.graphics.Rect
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityNodeInfo

class YesminAccessibilityService : AccessibilityService() {

    override fun onServiceConnected() {
        super.onServiceConnected()
        instance = this
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {}

    override fun onInterrupt() {}

    override fun onDestroy() {
        super.onDestroy()
        instance = null
    }

    fun readCurrentScreenText(): String {
        val root = rootInActiveWindow ?: return ""
        val sb = StringBuilder()
        extractTextRecursive(root, sb, 0)
        return sb.toString().take(2500)
    }

    private fun extractTextRecursive(node: AccessibilityNodeInfo?, sb: StringBuilder, depth: Int) {
        if (node == null || depth > 14) return
        val text = node.text?.toString()?.trim()
        val desc = node.contentDescription?.toString()?.trim()
        if (!text.isNullOrEmpty()) sb.append(text).append(" | ")
        else if (!desc.isNullOrEmpty()) sb.append("[").append(desc).append("] | ")

        for (i in 0 until node.childCount) {
            extractTextRecursive(node.getChild(i), sb, depth + 1)
        }
    }

    fun clickNodeByText(query: String): Boolean {
        val root = rootInActiveWindow ?: return false
        val targetNode = findNodeByTextRecursive(root, query.trim().lowercase()) ?: return false

        var clickable: AccessibilityNodeInfo? = targetNode
        while (clickable != null && !clickable.isClickable) {
            clickable = clickable.parent
        }
        if (clickable != null && clickable.performAction(AccessibilityNodeInfo.ACTION_CLICK)) {
            return true
        }

        val rect = Rect()
        targetNode.getBoundsInScreen(rect)
        if (!rect.isEmpty) {
            tapAtCoordinates(rect.centerX().toFloat(), rect.centerY().toFloat())
            return true
        }
        return false
    }

    private fun findNodeByTextRecursive(node: AccessibilityNodeInfo?, query: String): AccessibilityNodeInfo? {
        if (node == null) return null
        val text = node.text?.toString()?.lowercase() ?: ""
        val desc = node.contentDescription?.toString()?.lowercase() ?: ""
        if (text.contains(query) || desc.contains(query)) return node

        for (i in 0 until node.childCount) {
            val found = findNodeByTextRecursive(node.getChild(i), query)
            if (found != null) return found
        }
        return null
    }

    fun tapAtCoordinates(x: Float, y: Float) {
        val path = Path().apply { moveTo(x, y) }
        val stroke = GestureDescription.StrokeDescription(path, 0, 60)
        val gesture = GestureDescription.Builder().addStroke(stroke).build()
        dispatchGesture(gesture, null, null)
    }

    fun scrollScreen(direction: String): Boolean {
        val metrics = resources.displayMetrics
        val midX = metrics.widthPixels / 2f
        val startY = if (direction.equals("DOWN", true)) metrics.heightPixels * 0.75f else metrics.heightPixels * 0.25f
        val endY = if (direction.equals("DOWN", true)) metrics.heightPixels * 0.25f else metrics.heightPixels * 0.75f

        val path = Path().apply {
            moveTo(midX, startY)
            lineTo(midX, endY)
        }
        val stroke = GestureDescription.StrokeDescription(path, 0, 320)
        val gesture = GestureDescription.Builder().addStroke(stroke).build()
        return dispatchGesture(gesture, null, null)
    }

    fun performSystemNavigation(navType: String): Boolean {
        return when (navType.uppercase()) {
            "BACK" -> performGlobalAction(GLOBAL_ACTION_BACK)
            "HOME" -> performGlobalAction(GLOBAL_ACTION_HOME)
            "RECENTS" -> performGlobalAction(GLOBAL_ACTION_RECENTS)
            else -> false
        }
    }

    companion object {
        @Volatile
        var instance: YesminAccessibilityService? = null

        fun isEnabled(): Boolean = instance != null
    }
}
