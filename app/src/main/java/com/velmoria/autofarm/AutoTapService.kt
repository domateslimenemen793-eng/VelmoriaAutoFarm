package com.velmoria.autofarm

import android.accessibilityservice.AccessibilityService
import android.accessibilityservice.GestureDescription
import android.graphics.Color
import android.graphics.Path
import android.os.Handler
import android.os.Looper
import android.view.accessibility.AccessibilityEvent
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

data class FarmConfig(
    val attackX: Float = 910f,
    val attackY: Float = 780f,
    val attackIntervalMs: Long = 450L,

    val walkX: Float = 145f,
    val walkY: Float = 760f,
    val walkIntervalMs: Long = 1600L,

    val ultiX: Float = 760f,
    val ultiY: Float = 560f,
    val ultiIntervalMs: Long = 3500L,

    val smallPotX: Float = 430f,
    val smallPotY: Float = 885f,
    val potCooldownMs: Long = 2200L,

    val hpBarStartX: Float = 438f,
    val hpBarEndX: Float = 562f,
    val hpBarY: Float = 682f,
    val hpThresholdPct: Int = 60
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
    private var walkAngleIndex = 0
    private var busyUntilMs = 0L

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

            // 1. Can analizi geçerli ise ve can eşiğin altındaysa küçük pot bas
            val effectiveCooldown = if (hpPct != null && hpPct < (cfg.hpThresholdPct / 2)) {
                (cfg.potCooldownMs * 0.75).toLong().coerceAtLeast(600L)
            } else {
                cfg.potCooldownMs
            }

            if (hpPct != null && hpPct <= cfg.hpThresholdPct && (now - lastPotMs >= effectiveCooldown) && now >= busyUntilMs) {
                tap((cfg.smallPotX / 1000f) * width, (cfg.smallPotY / 1000f) * height)
                lastPotMs = now
                statusNote = "Pot (%$hpPct)"
            } else if (hpPct != null) {
                statusNote = "Can %$hpPct"
            } else {
                statusNote = "Can ?"
            }

            // 2. Saldırı butonu
            if (now - lastAttackMs >= cfg.attackIntervalMs && now >= busyUntilMs) {
                tap((cfg.attackX / 1000f) * width, (cfg.attackY / 1000f) * height)
                lastAttackMs = now
            }

            // 3. Ulti / yetenek butonu
            if (now - lastUltiMs >= cfg.ultiIntervalMs && now >= busyUntilMs) {
                tap((cfg.ultiX / 1000f) * width, (cfg.ultiY / 1000f) * height)
                lastUltiMs = now
            }

            // 4. Kendiliğinden yürüme: sol analog joystick merkezinden dışa doğru sürükle/bırak
            if (now - lastWalkMs >= cfg.walkIntervalMs && now >= busyUntilMs) {
                val anglesDeg = listOf(0.0, 45.0, 90.0, 135.0, 180.0, 225.0, 270.0, 315.0)
                val rad = Math.toRadians(anglesDeg[walkAngleIndex % anglesDeg.size])
                walkAngleIndex++

                val radiusNorm = 52f
                val startX = ((cfg.walkX / 1000f) * width).coerceIn(1f, width - 2f)
                val startY = ((cfg.walkY / 1000f) * height).coerceIn(1f, height - 2f)
                val endX = ((cfg.walkX + (cos(rad) * radiusNorm).toFloat()).coerceIn(0f, 1000f) / 1000f) * width
                val endY = ((cfg.walkY + (sin(rad) * radiusNorm).toFloat()).coerceIn(0f, 1000f) / 1000f) * height

                dragJoystick(startX, startY, endX, endY, 650L)
                lastWalkMs = now
            }

            handler.postDelayed(this, 140L)
        }
    }

    private fun estimateHpPercentage(cfg: FarmConfig): Int? {
        val captureService = ScreenCaptureService.instance ?: return null
        if (cfg.hpBarEndX <= cfg.hpBarStartX) return null

        val sampleCount = 11
        var activeSamples = 0
        var validSamples = 0

        for (i in 0 until sampleCount) {
            val frac = i.toFloat() / (sampleCount - 1).toFloat()
            val sx = cfg.hpBarStartX + (cfg.hpBarEndX - cfg.hpBarStartX) * frac
            val pixel = captureService.sampleNormalizedPixel(sx, cfg.hpBarY) ?: continue
            validSamples++

            val r = Color.red(pixel)
            val g = Color.green(pixel)
            val b = Color.blue(pixel)

            // Dolu kırmızı can barı: belirgin kırmızı kanal, düşük yeşil/mavi ve yeterli parlaklık
            val isRedHp = r >= 135 && g <= 95 && b <= 95 && (r - g) >= 55 && (r - b) >= 55
            if (isRedHp) {
                activeSamples++
            }
        }

        // Hiçbir örnek okunamadıysa veya boş/koyu ekran/menü yüzünden %0'a takılıyorsa güvenilmez say
        if (validSamples < (sampleCount / 2) || activeSamples == 0) return null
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
        walkAngleIndex = 0
        busyUntilMs = 0L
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
        val stroke = GestureDescription.StrokeDescription(path, 0L, 65L)
        val gesture = GestureDescription.Builder().addStroke(stroke).build()
        busyUntilMs = System.currentTimeMillis() + 95L
        dispatchGesture(gesture, null, null)
    }

    private fun dragJoystick(startX: Float, startY: Float, endX: Float, endY: Float, durationMs: Long) {
        val path = Path().apply {
            moveTo(startX, startY)
            lineTo(endX, endY)
        }
        val stroke = GestureDescription.StrokeDescription(path, 0L, durationMs)
        val gesture = GestureDescription.Builder().addStroke(stroke).build()
        busyUntilMs = System.currentTimeMillis() + durationMs + 30L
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
