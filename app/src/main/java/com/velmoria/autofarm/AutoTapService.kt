package com.velmoria.autofarm

import android.accessibilityservice.AccessibilityService
import android.accessibilityservice.GestureDescription
import android.graphics.Path
import android.os.Handler
import android.os.Looper
import android.view.accessibility.AccessibilityEvent

data class TapTarget(
    val normX: Float,
    val normY: Float,
    val intervalMs: Long,
    var lastRunMs: Long = 0L
)

class AutoTapService : AccessibilityService() {

    private val handler = Handler(Looper.getMainLooper())
    var isRunning = false
        private set

    override fun onServiceConnected() {
        super.onServiceConnected()
        instance = this
    }

    override fun onDestroy() {
        stopLoop()
        instance = null
        super.onDestroy()
    }

    private val loopRunnable = object : Runnable {
        override fun run() {
            if (!isRunning) return

            val now = System.currentTimeMillis()
            val metrics = resources.displayMetrics
            val width = metrics.widthPixels.toFloat()
            val height = metrics.heightPixels.toFloat()

            for (target in targets) {
                if (now - target.lastRunMs >= target.intervalMs) {
                    val px = (target.normX / 1000f) * width
                    val py = (target.normY / 1000f) * height
                    tap(px, py)
                    target.lastRunMs = now
                }
            }
            handler.postDelayed(this, 100L)
        }
    }

    fun startLoop() {
        if (isRunning) return
        isRunning = true
        targets.forEach { it.lastRunMs = 0L }
        handler.post(loopRunnable)
    }

    fun stopLoop() {
        isRunning = false
        handler.removeCallbacks(loopRunnable)
    }

    private fun tap(x: Float, y: Float) {
        val path = Path().apply { moveTo(x, y) }
        val stroke = GestureDescription.StrokeDescription(path, 0L, 60L)
        val gesture = GestureDescription.Builder().addStroke(stroke).build()
        dispatchGesture(gesture, null, null)
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {}
    override fun onInterrupt() {
        stopLoop()
    }

    companion object {
        var instance: AutoTapService? = null
        val targets = mutableListOf(
            TapTarget(900f, 800f, 500L),
            TapTarget(800f, 900f, 10000L)
        )

        fun updateTargets(
            attackX: Float, attackY: Float, attackInterval: Long,
            potX: Float, potY: Float, potInterval: Long
        ) {
            targets.clear()
            targets.add(TapTarget(attackX, attackY, attackInterval))
            targets.add(TapTarget(potX, potY, potInterval))
        }
    }
}
