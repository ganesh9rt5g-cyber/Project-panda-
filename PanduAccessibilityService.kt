package com.example.service

import android.accessibilityservice.AccessibilityService
import android.accessibilityservice.GestureDescription
import android.graphics.Path
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityNodeInfo

class PanduAccessibilityService : AccessibilityService() {

    override fun onServiceConnected() {
        super.onServiceConnected()
        instance = this
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) = Unit

    override fun onInterrupt() = Unit

    override fun onDestroy() {
        super.onDestroy()
        if (instance === this) instance = null
    }

    fun scrollDown(): Boolean {
        val dm = resources.displayMetrics
        val x = dm.widthPixels / 2f
        val startY = dm.heightPixels * 0.72f
        val endY = dm.heightPixels * 0.28f
        return swipe(x, startY, x, endY)
    }

    fun scrollUp(): Boolean {
        val dm = resources.displayMetrics
        val x = dm.widthPixels / 2f
        val startY = dm.heightPixels * 0.28f
        val endY = dm.heightPixels * 0.72f
        return swipe(x, startY, x, endY)
    }

    fun readVisibleScreenSummary(): String {
        val root = rootInActiveWindow ?: return "Koi active screen text nahi mila."
        val texts = mutableListOf<String>()
        collectText(root, texts, limit = 18)
        return if (texts.isEmpty()) "Screen blank ya protected lag rahi hai." else texts.joinToString(" | ")
    }

    private fun collectText(node: AccessibilityNodeInfo?, out: MutableList<String>, limit: Int) {
        if (node == null || out.size >= limit) return
        val txt = node.text?.toString()?.trim()
        if (!txt.isNullOrEmpty() && txt.length > 1) {
            out.add(txt)
        }
        for (i in 0 until node.childCount) {
            collectText(node.getChild(i), out, limit)
        }
    }

    private fun swipe(x1: Float, y1: Float, x2: Float, y2: Float): Boolean {
        val path = Path().apply {
            moveTo(x1, y1)
            lineTo(x2, y2)
        }
        val gesture = GestureDescription.Builder()
            .addStroke(GestureDescription.StrokeDescription(path, 0L, 320L))
            .build()
        return dispatchGesture(gesture, null, null)
    }

    companion object {
        @Volatile
        var instance: PanduAccessibilityService? = null
            private set
    }
}
