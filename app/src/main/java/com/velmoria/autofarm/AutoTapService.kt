package com.velmoria.autofarm

import android.accessibilityservice.AccessibilityService
import android.accessibilityservice.GestureDescription
import android.graphics.Color
import android.graphics.Path
import android.os.Handler
import android.os.Looper
import android.view.accessibility.AccessibilityEvent
import kotlin.math.roundToInt

data class FarmConfig(
    val attackX: Float = 900f,
    val attackY: Float = 800f,
    val attackIntervalMs: Long = 500L,

    val walkX: Float = 650f,
    val walkY: Float = 550f,
    val walkIntervalMs: Long = 2500L,

    val ultiX: Float = 780f,
    val ultiY: Float = 720f,
    val ultiIntervalMs: Long = 5000L,

    val smallPotX: Float = 350f,
    val smallPotY: Float = 920f,
    val potCooldownMs: Long = 2500L,

    val hpBarStartX: Float = 120f,
    val hpBarEndX: Float = 320f,
    val hpBarY: Float = 880f,
    val hpThresholdPct: Int = 55
)

class AutoTapService : AccessibilityService() {

    private val handler = Handler(Looper.getMainLooper())
    var isRunning = false
        private set

    var lastEstimatedHpPct: Int? = null
        private set

    var statusNote: String = "Hazır"
        private set

    private var lastAttackMs = 0L
    private var lastWalkMs = 0L
    private var lastUltiMs = 0L
    private var lastPotMs = 0L
    private var walkStepIndex = 0

    override fun onServiceConnected() {
        super.onServiceConnected()
        instance = this
    }

    override fun onDestroy() {
        stopLoop()
        if (instance == this) instance = null
        super.onDestroy()
    }

    private val loopRunnable = object : Runnable {
        override fun run() {
            if (!isRunning) return

            val now = System.currentTimeMillis()
            val metrics = resources.displayMetrics
            val width = metrics.widthPixels.toFloat()
            val height = metrics.heightPixels.toFloat()
            val cfg = config

            val hpPct = estimateHpPercentage(cfg)
            lastEstimatedHpPct = hpPct

            // 1. Öncelik: Can belirlenen eşiğin altındaysa en küçük pottan bas
            val effectiveCooldown = if (hpPct != null && hpPct < (cfg.hpThresholdPct / 2)) {
                (cfg.potCooldownMs * 0.65).toLong().coerceAtLeast(400L)
            } else {
                cfg.potCooldownMs
            }

            if (hpPct != null && hpPct <= cfg.hpThresholdPct && (now - lastPotMs >= effectiveCooldown)) {
                tap((cfg.smallPotX / 1000f) * width, (cfg.smallPotY / 1000f) * height)
                lastPotMs = now
                statusNote = "Pot basıldı (%$hpPct)"
            } else if (hpPct != null) {
                statusNote = "Can ~%$hpPct"
            } else {
                statusNote = "Zamanlı mod"
            }

            // 2. Saldırı döngüsü
            if (now - lastAttackMs >= cfg.attackIntervalMs) {
                tap((cfg.attackX / 1000f) * width, (cfg.attackY / 1000f) * height)
                lastAttackMs = now
            }

            // 3. Ulti döngüsü (can çok kritik değilse ve pot ile çakışmıyorsa)
            val criticalLowHp = hpPct != null && hpPct < 25
            if (!criticalLowHp && (now - lastUltiMs >= cfg.ultiIntervalMs)) {
                tap((cfg.ultiX / 1000f) * width, (cfg.ultiY / 1000f) * height)
                lastUltiMs = now
            }

            // 4. Kendiliğinden yürüme (kısa mikro-sapmalarla tek noktaya kilitlenmeyi azaltır)
            val recentCombatOrPot = (now - lastPotMs) < 600L
            if (!recentCombatOrPot && (now - lastWalkMs >= cfg.walkIntervalMs)) {
                val jitterX = when (walkStepIndex % 3) {
                    0 -> 0f
                    1 -> 28f
                    else -> -28f
                }
                val jitterY = when (walkStepIndex % 3) {
                    0 -> 0f
                    1 -> -22f
                    else -> 22f
                }
                walkStepIndex++

                val wx = ((cfg.walkX + jitterX).coerceIn(0f, 1000f) / 1000f) * width
                val wy = ((cfg.walkY + jitterY).coerceIn(0f, 1000f) / 1000f) * height
                tap(wx, wy)
                lastWalkMs = now
            }

            handler.postDelayed(this, 120L)
        }
    }

    private fun estimateHpPercentage(cfg: FarmConfig): Int? {
        val captureService = ScreenCaptureService.instance ?: return null
        val sampleCount = 9
        if (cfg.hpBarEndX <= cfg.hpBarStartX) return null
        // Tüm noktalar aynı kareden okunur; ekran değişmediyse son değer geçerlidir
        val frame = captureService.acquireFrame() ?: return lastEstimatedHpPct

        var activeSamples = 0
        var validSamples = 0

        for (i in 0 until sampleCount) {
            val frac = i.toFloat() / (sampleCount - 1).toFloat()
            val sx = cfg.hpBarStartX + (cfg.hpBarEndX - cfg.hpBarStartX) * frac
            val pixel = captureService.samplePixel(frame, sx, cfg.hpBarY) ?: continue
            validSamples++

            val r = Color.red(pixel)
            val g = Color.green(pixel)
            val b = Color.blue(pixel)

            // Can barının kırmızı/dolu segmenti için esnek renk kontrolü
            val isHpSegment = r >= 120 && (r - g) >= 25 && (r - b) >= 25
            if (isHpSegment) {
                activeSamples++
            }
        }

        frame.close()
        if (validSamples == 0) return null
        return ((activeSamples.toFloat() / validSamples.toFloat()) * 100f).roundToInt().coerceIn(0, 100)
    }

    fun startLoop() {
        if (isRunning) return
        handler.removeCallbacks(loopRunnable)
        isRunning = true
        lastAttackMs = 0L
        lastWalkMs = 0L
        lastUltiMs = 0L
        lastPotMs = 0L
        walkStepIndex = 0
        lastEstimatedHpPct = null
        statusNote = "Başladı"
        handler.post(loopRunnable)
    }

    fun stopLoop() {
        isRunning = false
        handler.removeCallbacks(loopRunnable)
        statusNote = "Durduruldu"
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
        var config: FarmConfig = FarmConfig()
    }
}
